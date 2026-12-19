package com.canvis.lib.spring.util;

import com.canvis.lib.utility.dto.PageInfo;
import com.canvis.lib.utility.dto.rest.RestContext;

public record RestContextProxy(RestContext context) {

  public static RestContextProxy of(RestContext context) {
    return new RestContextProxy(context);
  }

  public void pageInfo(PageInfo<?> pageInfo) {
    context.sessionData().put("pageInfo", pageInfo);
  }

  public PageInfo<?> pageInfo() {
    Object value = context.sessionData().get("pageInfo");
    return value instanceof PageInfo<?> pageInfo ? pageInfo : null;
  }

  public void cursorHasPreviousPage(Boolean value) {
    context.sessionData().put("cursorHasPreviousPage", value);
  }

  public Boolean cursorHasPreviousPage() {
    return (Boolean) context.sessionData().get("cursorHasPreviousPage");
  }

  public void cursorHasNextPage(Boolean value) {
    context.sessionData().put("cursorHasNextPage", value);
  }

  public Boolean cursorHasNextPage() {
    return (Boolean) context.sessionData().get("cursorHasNextPage");
  }
}
