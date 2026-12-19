package com.canvis.lib.spring.util;

import com.canvis.lib.utility.dto.PageInfo;
import com.canvis.lib.utility.util.PageHelper;
import java.util.function.Function;
import org.springframework.data.domain.Page;

public final class PageConvertor {

  public static final Function<Page<?>, PageInfo<?>> SPRING_PAGE_CONVERTOR = page -> PageInfo.of()
      .data(page.getContent().toArray())
      .pageSize(page.getSize())
      .pageNum(page.getNumber() + 1)
      .totalCount((int) page.getTotalElements())
      .build();

  private PageConvertor() {
  }

  public static PageInfo<?> convert(Page<?> page, PageInfo<?> oriPageInfo) {
    return PageHelper.of(page, SPRING_PAGE_CONVERTOR).copy()
        .oriQuery(oriPageInfo == null ? null : oriPageInfo.oriQuery())
        .build();
  }
}
