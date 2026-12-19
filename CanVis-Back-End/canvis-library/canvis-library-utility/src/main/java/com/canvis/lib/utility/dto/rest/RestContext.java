package com.canvis.lib.utility.dto.rest;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.apache.commons.lang3.tuple.Pair;

/**
 * Per-request state shared by interceptors and controllers. Lives in a
 * {@link ThreadLocal} owned by the service layer interceptor.
 */
public record RestContext(Map<String, String> headers, Map<String, Object> sessionData) {

  public static RestContext of(List<Pair<String, String>> headerPairs) {
    Map<String, String> map = new LinkedHashMap<>();
    if (headerPairs != null) {
      headerPairs.forEach(h -> map.put(h.getKey().toLowerCase(), h.getValue()));
    }
    return new RestContext(map, new ConcurrentHashMap<>());
  }

  public String header(String name) {
    return headers.get(name.toLowerCase());
  }

  public String requestId() {
    return header("x-request-id");
  }

  public static RestContext empty() {
    return new RestContext(new LinkedHashMap<>(), new ConcurrentHashMap<>());
  }

  public List<Pair<String, String>> headerPairs() {
    List<Pair<String, String>> pairs = new ArrayList<>();
    headers.forEach((k, v) -> pairs.add(Pair.of(k, v)));
    return pairs;
  }
}
