package com.canvis.lib.utility.util;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Test double. Register canned responses with {@link #simulate(String, String, String)}
 * and every {@link HttpUtil} call is served from memory instead of the network.
 */
public class HttpSimulatorUtil extends HttpUtil {

  private static final Map<String, String> RESP_POOL = new ConcurrentHashMap<>();

  protected HttpSimulatorUtil() {
    super(null);
  }

  public static HttpUtil of() {
    return new HttpSimulatorUtil();
  }

  public static void simulate(String method, String url, String body) {
    RESP_POOL.put(key(method, url), body);
  }

  public static void reset() {
    RESP_POOL.clear();
  }

  @Override
  public <Res> ResponseHolder<Res> get(String url, Class<Res> type) {
    return respond("GET", url, type);
  }

  @Override
  public ResponseHolder<String> getPlainText(String url) {
    return respond("GET", url, String.class);
  }

  @Override
  public <Res> ResponseHolder<Res> post(String url, Object body, Class<Res> type) {
    return respond("POST", url, type);
  }

  @Override
  public ResponseHolder<String> postAndReturnPlainText(String url, Object body) {
    return respond("POST", url, String.class);
  }

  @Override
  public <Res> ResponseHolder<Res> put(String url, Object body, Class<Res> type) {
    return respond("PUT", url, type);
  }

  @Override
  public <Res> ResponseHolder<Res> delete(String url, Class<Res> type) {
    return respond("DELETE", url, type);
  }

  @Override
  public <Res> ResponseHolder<Res> patch(String url, Object body, Class<Res> type) {
    return respond("PATCH", url, type);
  }

  private <Res> ResponseHolder<Res> respond(String method, String url, Class<Res> type) {
    String body = RESP_POOL.get(key(method, url));
    if (body == null) {
      return new ResponseHolder<>(404, java.util.List.of(), null, null,
          new com.canvis.lib.utility.dto.ErrorResponseDto("not-found", null, "No simulated response for " + url));
    }
    Res obj = (type == String.class) ? type.cast(body) : JsonUtil.parse(body, type);
    return new ResponseHolder<>(200, java.util.List.of(), body, obj, null);
  }

  private static String key(String method, String url) {
    return method + ":" + url;
  }
}
