package com.canvis.lib.utility.util;

import com.canvis.lib.utility.dto.ErrorResponseDto;
import com.canvis.lib.utility.exception.HttpIOError;
import com.canvis.lib.utility.exception.InterruptedError;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.ImmutablePair;
import org.apache.commons.lang3.tuple.Pair;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Thin wrapper around {@link java.net.http.HttpClient}. Every call returns a
 * {@link ResponseHolder} so the caller can decide whether an error body is an
 * expected outcome; brokers normally pass the holder to
 * {@code ErrorHelper.checkAndThrow(...)}.
 */
public class HttpUtil {

  private static final Logger logger = LoggerFactory.getLogger(HttpUtil.class);

  private static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(30);

  private final HttpClient client;

  protected HttpUtil(HttpClient client) {
    this.client = client;
  }

  public static HttpUtil of() {
    return new HttpUtil(HttpClient.newBuilder().connectTimeout(DEFAULT_TIMEOUT).build());
  }

  public static HttpUtil of(HttpClient client) {
    return new HttpUtil(client);
  }

  public <Res> ResponseHolder<Res> get(String url, Class<Res> type) {
    return execute(request(url).GET().build(), type);
  }

  public ResponseHolder<String> getPlainText(String url) {
    return execute(request(url).GET().build(), String.class);
  }

  public <Res> ResponseHolder<Res> post(String url, Object body, Class<Res> type) {
    return execute(request(url).POST(payload(body)).build(), type);
  }

  public ResponseHolder<String> postAndReturnPlainText(String url, Object body) {
    return execute(request(url).POST(payload(body)).build(), String.class);
  }

  public <Res> ResponseHolder<Res> put(String url, Object body, Class<Res> type) {
    return execute(request(url).PUT(payload(body)).build(), type);
  }

  public <Res> ResponseHolder<Res> delete(String url, Class<Res> type) {
    return execute(request(url).DELETE().build(), type);
  }

  public <Res> ResponseHolder<Res> patch(String url, Object body, Class<Res> type) {
    return execute(request(url).method("PATCH", payload(body)).build(), type);
  }

  public ResponseHolder<byte[]> download(String url) {
    try {
      HttpResponse<byte[]> resp = client.send(request(url).GET().build(), HttpResponse.BodyHandlers.ofByteArray());
      return new ResponseHolder<>(resp.statusCode(), headers(resp), null, resp.body(), null);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new InterruptedError("Interrupted while calling " + url, e);
    } catch (Exception e) {
      throw new HttpIOError("Failed to call " + url, e);
    }
  }

  private <Res> ResponseHolder<Res> execute(HttpRequest request, Class<Res> type) {

    try {
      HttpResponse<String> resp = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
      int status = resp.statusCode();
      String body = resp.body();

      if (type == String.class) {
        return new ResponseHolder<>(status, headers(resp), body, type.cast(body), null);
      }

      if (status >= 200 && status < 300) {
        Res obj = StringUtils.isBlank(body) ? null : JsonUtil.parse(body, type);
        return new ResponseHolder<>(status, headers(resp), body, obj, null);
      }

      ErrorResponseDto error = null;
      if (StringUtils.isNotBlank(body)) {
        try {
          error = JsonUtil.parse(body, ErrorResponseDto.class);
        } catch (Exception e) {
          logger.debug("Non JSON error body from {}: {}", request.uri(), body);
        }
      }
      return new ResponseHolder<>(status, headers(resp), body, null, error);

    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new InterruptedError("Interrupted while calling " + request.uri(), e);
    } catch (HttpIOError | InterruptedError e) {
      throw e;
    } catch (Exception e) {
      throw new HttpIOError("Failed to call " + request.uri(), e);
    }
  }

  private static HttpRequest.Builder request(String url) {
    return HttpRequest.newBuilder(URI.create(url)).timeout(DEFAULT_TIMEOUT)
        .header("Accept", "application/json");
  }

  private static HttpRequest.BodyPublisher payload(Object body) {
    if (body == null) {
      return HttpRequest.BodyPublishers.noBody();
    }
    if (body instanceof byte[] bytes) {
      return HttpRequest.BodyPublishers.ofByteArray(bytes);
    }
    return HttpRequest.BodyPublishers.ofString(JsonUtil.render(body), StandardCharsets.UTF_8);
  }

  private static List<Pair<String, String>> headers(HttpResponse<?> resp) {
    List<Pair<String, String>> result = new ArrayList<>();
    Optional.ofNullable(resp.headers()).ifPresent(h -> h.map().forEach(
        (k, vs) -> vs.forEach(v -> result.add(new ImmutablePair<>(k, v)))));
    return result;
  }

  public record ResponseHolder<Res>(Integer httpStatus, List<Pair<String, String>> headers, String body,
      Res obj, ErrorResponseDto error) {

    public boolean isSuccessful() {
      return httpStatus != null && httpStatus >= 200 && httpStatus < 300;
    }

    public Map<String, String> headerMap() {
      Map<String, String> map = new java.util.LinkedHashMap<>();
      if (headers != null) {
        headers.forEach(h -> map.put(h.getKey().toLowerCase(), h.getValue()));
      }
      return map;
    }
  }
}
