package com.canvis.service.core.web;

import com.canvis.lib.spring.util.RestContextProxy;
import com.canvis.service.core.interceptor.RestContextHolder;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class ApplicationWebConfig implements WebMvcConfigurer {

  private final com.canvis.service.core.interceptor.RestContextInterceptor restContextInterceptor;

  public ApplicationWebConfig(
      com.canvis.service.core.interceptor.RestContextInterceptor restContextInterceptor) {
    this.restContextInterceptor = restContextInterceptor;
  }

  @Override
  public void addInterceptors(InterceptorRegistry registry) {
    registry.addInterceptor(restContextInterceptor).addPathPatterns("/api/**");
  }

  public RestContextProxy context() {
    return RestContextHolder.proxy();
  }
}
