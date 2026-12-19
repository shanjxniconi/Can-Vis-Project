package com.canvis.service.core.dto;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.canvis.lib.utility.dto.PageInfo;
import com.canvis.lib.utility.util.JsonUtil;
import org.junit.jupiter.api.Test;

class PageInfoJsonTest {

  @Test
  void serializesData() {
    PageInfo<?> info = PageInfo.of().data(new String[] {"a", "b"}).pageSize(10).pageNum(1).totalCount(2).build();
    String json = JsonUtil.render(info);
    System.out.println("JSON=" + json);
    assertTrue(json.contains("\"data\""));
  }
}
