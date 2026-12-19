package com.canvis.lib.utility.util;

import com.canvis.lib.utility.dto.PageInfo;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.Pair;

public record PageHelper(PageInfo<?> pageInfo) {

  private final static String PAGE_NUM = "pageNum";
  private final static String PAGE_SIZE = "pageSize";

  private final static Function<Map<String, String>, PageInfo<?>> DEFAULT_CVT = queries -> PageInfo.of()
    .pageNum(queries.get(PAGE_NUM)).pageSize(queries.get(PAGE_SIZE)).oriQuery(removePageInfoAndRebuildQuery(queries)).build();

  public static PageHelper of(PageInfo<?> pageInfo) {
    return new PageHelper(pageInfo);
  }

  public static PageHelper of(final Map<String, String> queries) {
    return of(queries, DEFAULT_CVT);
  }

  public static PageHelper of(List<Pair<String, String>> headers) {
    return PageHelper.of(headers, (String) null);
  }

  public static PageHelper of(List<Pair<String, String>> headers, String oriQuery) {

    assert headers != null;
    final Map<String, String> queries = new LinkedHashMap<>();
    headers.forEach(h -> queries.put(h.getKey().toLowerCase(), h.getValue()));

    PageInfo<?> pageInfo = PageInfo.of().oriQuery(oriQuery)
      .pageNum(queries.get("x-canvis-pagenum")).pageSize(queries.get("x-canvis-pagesize")).totalCount(queries.get("x-canvis-totalcount"))
      .build();

    return PageHelper.of(pageInfo);
  }

  public static <F> PageHelper of(F data, Function<F, PageInfo<?>> cvt) {
    return new PageHelper(cvt.apply(data));
  }

  private static String removePageInfoAndRebuildQuery(final Map<String, String> queries) {
    final Map<String, String> newQueries = new LinkedHashMap<>();
    queries.keySet().stream().filter(k -> !StringUtils.equalsAnyIgnoreCase(k, PAGE_NUM, PAGE_SIZE))
      .forEach(k -> newQueries.put(k, queries.get(k)));
    return StringUtil.urlQuery(newQueries);
  }

  public PageInfo<?> next() {
    return hasNext() ? pageInfo.copy().pageNum(pageInfo.pageNum() + 1).build() : null;
  }

  public PageInfo<?> prev() {
    return hasPrev() ? pageInfo.copy().pageNum(pageInfo.pageNum() - 1).build() : null;
  }

  public PageInfo<?> first() {
    return pageInfo.copy().pageNum(1).build();
  }

  public PageInfo<?> last() {
    int totalPages = getTotalPages();
    return pageInfo.copy().pageNum(totalPages).build();
  }

  public PageInfo.PageInfoBuilder copy() {
    return pageInfo.copy();
  }

  public String oriQuery() {
    return pageInfo != null ? pageInfo.oriQuery() : null;
  }

  public String raw() {
    return pageInfo != null ? pageInfo.raw() : null;
  }

  public Integer pageSize() {
    return pageInfo != null ? pageInfo.pageSize() : null;
  }

  public Integer pageNum() {
    return pageInfo != null ? pageInfo.pageNum() : null;
  }

  public String query() {
    String oriQuery = oriQuery();
    String pageRaw = Optional.ofNullable(pageInfo).map(PageInfo::raw).orElse("");
    return StringUtils.isNotBlank(oriQuery) ? oriQuery + "&" + pageRaw : pageRaw;
  }

  public String previousQuery() {
    if (hasPrev()) {
      String pageRaw = Optional.ofNullable(prev()).map(PageInfo::raw).orElse("");
      return StringUtils.isNotBlank(oriQuery()) ? oriQuery() + "&" + pageRaw : pageRaw;
    } else {
      return oriQuery();
    }
  }

  public String nextQuery() {
    if (hasNext()) {
      String pageRaw = Optional.ofNullable(next()).map(PageInfo::raw).orElse("");
      return StringUtils.isNotBlank(oriQuery()) ? oriQuery() + "&" + pageRaw : pageRaw;
    } else {
      return oriQuery();
    }
  }

  public boolean hasPrev() {
    return pageInfo != null && pageInfo.pageNum() > 1;
  }

  public boolean hasNext() {
    if (pageInfo == null || pageInfo.pageSize() == null || pageInfo.pageNum() == null || pageInfo.totalCount() == null) {
      return false;
    }
    int totalPageNum = getTotalPages();
    return pageInfo.pageNum() + 1 <= totalPageNum;
  }

  public int totalPages() {
    return getTotalPages();
  }

  private int getTotalPages() {
    return pageInfo != null
      ? pageInfo.pageSize() == 0 ? 1 : (int) Math.ceil(1.0 * pageInfo.totalCount() / pageInfo.pageSize())
      : 0;
  }

}
