package com.canvis.lib.utility.util;

import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.ImmutablePair;
import org.apache.commons.lang3.tuple.Pair;

import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Stream;

public final class StringUtil {

  private StringUtil() {}

  private static final String BASE32_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
  private static final Random RANDOM = new Random();

  public static String randomBase32String(int length) {
    StringBuilder sb = new StringBuilder(length);
    for (int i = 0; i < length; i++) {
      int index = RANDOM.nextInt(BASE32_CHARS.length());
      sb.append(BASE32_CHARS.charAt(index));
    }
    return sb.toString();
  }

  public static String quote(String str) {
    return Optional.ofNullable(str).map(s -> String.format("\"%s\"", s)).orElse(null);
  }

  public static String defaultIfBlank(String... str) {
    return (str == null) ? null : Stream.of(str).filter(StringUtils::isNotBlank).findFirst().orElse(null);
  }

  public static Optional<String> opt(String str) {
    return StringUtils.isBlank(str) ? Optional.empty() : Optional.of(str);
  }

  public static String urlQuery(Map<String, String> queryData) {
    String[] queries = queryData.keySet().stream().sorted().filter(k -> StringUtils.isNotBlank(queryData.get(k)))
      .map(k -> String.format("%s=%s", k, queryData.get(k))).toArray(String[]::new);
    return StringUtils.join(queries, "&");
  }

  public static String urlEncodedQuery(Map<String, String> queryData) {
    return urlEncodedQuery(queryData, "&");
  }

  public static String urlEncodedQuery(Map<String, String> queryData, String separator) {
    String[] queries = queryData.keySet().stream().sorted().filter(k -> StringUtils.isNotBlank(queryData.get(k)))
      .map(k -> String.format("%s=%s", k, urlDataEncode(queryData.get(k)))).toArray(String[]::new);
    return StringUtils.join(queries, separator);
  }

  public static Map<String, String> parseUrlEncodedQuery4Map(String query) {
    return parseUrlEncodedQuery4Map(query, "&");
  }

  public static Map<String, String> parseUrlEncodedQuery4Map(String query, String separator) {

    Map<String, String> pairs = new LinkedHashMap<>();
    if (StringUtils.isBlank(query)) {
      return pairs;
    }
    String[] queries = StringUtils.split(query, separator);
    Arrays.stream(queries).map(q -> StringUtils.split(q, "=")).filter(qs -> qs.length > 0)
      .forEach(qs -> pairs.put(qs[0], qs.length > 1 ? urlDataDecode(qs[1]) : ""));
    return pairs;
  }

  public static String urlQuery(List<Pair<String, String>> query) {
    String[] queries = query.stream().filter(pair -> StringUtils.isNotBlank(pair.getKey()) && StringUtils.isNotBlank(pair.getValue()))
      .map(pair -> String.format("%s=%s", pair.getKey(), pair.getValue())).toArray(String[]::new);
    return StringUtils.join(queries, "&");
  }

  public static String urlEncodedQuery(List<Pair<String, String>> query) {
    String[] queries = query.stream().filter(pair -> StringUtils.isNotBlank(pair.getKey()) && StringUtils.isNotBlank(pair.getValue()))
      .map(pair -> String.format("%s=%s", pair.getKey(), urlDataEncode(pair.getValue()))).toArray(String[]::new);
    return StringUtils.join(queries, "&");
  }

  public static List<ImmutablePair<String, String>> parseUrlEncodedQuery4List(String query) {

    List<ImmutablePair<String, String>> pairs = new LinkedList<>();
    String[] queries = StringUtils.split(query, "&");
    Arrays.stream(queries).map(q -> StringUtils.split(q, "=")).filter(qs -> qs.length > 0)
      .map(qs -> new ImmutablePair<>(qs[0], qs.length > 1 ? urlDataDecode(qs[1]) : ""))
      .forEach(pairs::add);
    return pairs;
  }

  public static String urlDataEncode(String data) {
    if(data == null) return null;
    return URLEncoder.encode(data, StandardCharsets.UTF_8);
  }

  public static String urlDataDecode(String data) {
    if(data == null) return null;
    return URLDecoder.decode(data, StandardCharsets.UTF_8);
  }

  public static String urlDataDecode4Email(String email) {
    if(email == null) return null;
    email = email.replace("+", "%2B").replace(" ", "%2B");
    return URLDecoder.decode(email, StandardCharsets.UTF_8);
  }

  public static String replace(String template, Map<String, String> map) {
    if(template == null || map == null || map.isEmpty()) {
      return template;
    }
    String text = template;
    for(String k : map.keySet()) {
      String key = String.format("{{%s}}", k);
      text = StringUtils.replace(text, key, StringUtils.defaultString(map.get(k)));
    }
    return text;
  }

  public static boolean isValidUrl(String url) {
    try {
      new URL(url); return true;
    } catch (MalformedURLException e) {
      return false;
    }
  }

  public static Map<String, String> getQueryParamsFromUrl(String urlString) {
    try {
      URL url = new URL(urlString);
      return getQueryParams(url.getQuery());
    } catch (MalformedURLException e) {
      return new LinkedHashMap<>();
    }
  }

  public static Map<String, String> getQueryParams(String query){
    Map<String, String> params = new HashMap<>();
    if (StringUtils.isBlank(query)) {
      return params;
    }
    String[] pairs = query.split("&");
    for (String pair : pairs) {
      int idx = pair.indexOf("=");
      String key = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8);
      String value = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
      params.put(key, value);
    }

    return params;
  }

  public static String format4HumanRead(String label) {

    if(StringUtils.isBlank(label)) {
      return label;
    }

    String[] lbs = StringUtils.split(label, "-_. ");
    String[] sts = Arrays.stream(lbs).map(String::toLowerCase)
      .map(s -> (s.length() > 1) ? Character.toString(s.charAt(0)).toUpperCase() + StringUtils.substring(s, 1) : s)
      .toArray(String[]::new);

    return StringUtils.join(sts, " ");
  }

  public static String cutWords(String ori, int maxLength) {

    if(StringUtils.isBlank(ori) || maxLength < 0) return ori;

    int len = 0;
    String[] tks = StringUtils.splitByWholeSeparator(ori, null);

    List<String> ls = new LinkedList<>();
    if(tks[0].length() > maxLength) {
      ls.add(StringUtils.substring(tks[0], 0, maxLength));
      len += maxLength;
    } else {
      ls.add(tks[0]);
      len += tks[0].length();
    }

    for(int i = 1; i < tks.length; i ++) {
      if(tks[i].length() + 1 + len < maxLength) {
        ls.add(tks[i]);
        len += tks[i].length();
      }
    }

    return StringUtils.join(ls, " ");
  }

  public static String mask(String ori, int prefix) {
    String masked;
    if(StringUtils.isBlank(ori)) {
      masked = null;
    } else if (prefix >= 0) {
      masked = StringUtils.substring(ori, 0, prefix) + StringUtils.repeat("*", ori.length() - prefix);
    } else {
      int start = Math.max(ori.length() + prefix, 0) ;
      masked = StringUtils.repeat("*", start) + StringUtils.substring(ori, start);
    }
    return masked;
  }

  public static String mask(String ori) {

    if(StringUtils.isBlank(ori)) return ori;

    int len = ori.length();
    String masked;
    switch(len) {
      case 0, 1, 2, 3, 4 -> masked = mask(ori, 0);
      case 5, 6, 7, 8, 9, 10, 11 -> masked = mask(ori, -2);
      default -> masked = mask(ori, -4);
    }
    return masked;
  }

}
