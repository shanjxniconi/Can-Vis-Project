package com.canvis.service.core.interceptor;

import com.canvis.lib.utility.dto.rest.RestContext;
import com.canvis.lib.spring.util.RestContextProxy;

public final class RestContextHolder {

  private static final ThreadLocal<RestContext> CONTEXT = new ThreadLocal<>();

  private RestContextHolder() {
  }

  public static void set(RestContext context) {
    CONTEXT.set(context);
  }

  public static RestContext get() {
    RestContext context = CONTEXT.get();
    return context == null ? RestContext.empty() : context;
  }

  public static RestContextProxy proxy() {
    return RestContextProxy.of(get());
  }

  public static void clear() {
    CONTEXT.remove();
  }
}
