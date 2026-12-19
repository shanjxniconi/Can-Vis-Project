package com.canvis.service.core.interceptor;

import com.canvis.lib.utility.dto.rest.RestContext;
import com.canvis.service.core.interceptor.RestContextHolder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.apache.commons.lang3.tuple.Pair;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class RestContextInterceptor implements HandlerInterceptor {

  @Override
  public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
    List<Pair<String, String>> headers = new ArrayList<>();
    Collections.list(request.getHeaderNames())
        .forEach(name -> headers.add(Pair.of(name, request.getHeader(name))));
    RestContextHolder.set(RestContext.of(headers));
    return true;
  }

  @Override
  public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler,
      Exception ex) {
    RestContextHolder.clear();
  }
}
