package com.canvis.lib.utility.dto;

import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_EMPTY;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import org.apache.commons.lang3.StringUtils;

import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;

@JsonPropertyOrder({"pageSize", "pageNum", "totalCount", "hasPreviousPage", "hasNextPage", "oriQuery"})
@JsonInclude(NON_EMPTY)
public record PageInfo<T>(
    @JsonProperty("data") T[] data,
    @JsonProperty("pageSize") Integer pageSize,
    @JsonProperty("pageNum") Integer pageNum,
    @JsonProperty("totalCount") Integer totalCount,
    @JsonProperty("hasPreviousPage") Boolean hasPreviousPage,
    @JsonProperty("hasNextPage") Boolean hasNextPage,
    @JsonProperty("oriQuery") String oriQuery
) {

  public static PageInfoBuilder of() {
    return new PageInfoBuilder();
  }

  public PageInfo(T[] data, Boolean hasPreviousPage, Boolean hasNextPage) {
    this(data, 0, 0, 0, hasPreviousPage, hasNextPage, "");
  }

  public PageInfoBuilder copy() {
    return of().data(data).pageSize(pageSize).pageNum(pageNum).totalCount(totalCount).oriQuery(oriQuery)
      .hasPreviousPage(hasPreviousPage).hasNextPage(hasNextPage);
  }

  public String raw() {
    return "pageSize=" + pageSize + "&pageNum=" + pageNum;
  }

  public Integer pageIndex() {
    return pageNum - 1;
  }

  public static class PageInfoBuilder {

    private List<Object> dataList = new LinkedList<>();
    private Integer pageSize = 500;
    private Integer pageNum = 1;
    private Integer totalCount;
    private Boolean hasPreviousPage;
    private Boolean hasNextPage;
    private String oriQuery;

    public PageInfo<?> build() {
      return new PageInfo<>(dataList.toArray(Object[]::new), pageSize, pageNum, totalCount, hasPreviousPage, hasNextPage, oriQuery);
    }

    public <T> PageInfoBuilder data(T[] data) {
      if(data != null) {
        dataList.addAll(Arrays.asList(data));
      }
      return this;
    }

    public PageInfoBuilder pageSize(Integer pageSize) {
      this.pageSize = pageSize != null ? pageSize : 500;
      return this;
    }

    public PageInfoBuilder pageSize(String pageSize) {
      this.pageSize = StringUtils.isNumeric(pageSize) ? Integer.parseInt(pageSize) : 500;
      return this;
    }

    public PageInfoBuilder pageNum(Integer pageNum) {
      this.pageNum = pageNum != null ? pageNum : 1;
      return this;
    }

    public PageInfoBuilder pageNum(String pageNum) {
      this.pageNum = StringUtils.isNumeric(pageNum) ? Integer.parseInt(pageNum) : 1;
      return this;
    }

    public PageInfoBuilder totalCount(Integer totalCount) {
      this.totalCount = totalCount;
      return this;
    }

    public PageInfoBuilder hasPreviousPage(Boolean hasPreviousPage) {
      this.hasPreviousPage = hasPreviousPage;
      return this;
    }

    public PageInfoBuilder hasNextPage(Boolean hasNextPage) {
      this.hasNextPage = hasNextPage;
      return this;
    }

    public PageInfoBuilder totalCount(String totalCount) {
      this.totalCount = StringUtils.isNumeric(totalCount) ? Integer.valueOf(totalCount) : null;
      return this;
    }

    public PageInfoBuilder totalCount(Long totalCount) {

      if(totalCount == null) {
        this.totalCount = null;
      } else if(totalCount == totalCount.intValue()) {
        this.totalCount = totalCount.intValue();
      } else {
        throw new RuntimeException("Invalid total count, the total count should less than [" + Integer.MAX_VALUE + "].");
      }
      return this;
    }

    public PageInfoBuilder oriQuery(String oriQuery) {
      this.oriQuery = oriQuery;
      return this;
    }

  }
}
