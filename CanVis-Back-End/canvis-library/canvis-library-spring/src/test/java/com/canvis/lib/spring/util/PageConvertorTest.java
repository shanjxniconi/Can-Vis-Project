package com.canvis.lib.spring.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.canvis.lib.utility.dto.PageInfo;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

class PageConvertorTest {

  @Test
  void keepsPageContent() {
    PageInfo<?> info = PageConvertor.convert(
        new PageImpl<>(List.of("a", "b"), PageRequest.of(0, 10), 2),
        PageInfo.of().pageSize(10).pageNum(1).build());
    assertEquals(2, info.data().length);
    assertEquals(2, info.totalCount());
  }

}
