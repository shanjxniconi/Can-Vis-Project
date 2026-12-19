package com.canvis.lib.spring.util;

import com.canvis.lib.utility.entity.IdEntity;
import com.canvis.lib.utility.exception.InvalidClientRequestException;
import org.apache.commons.lang3.BooleanUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public class CursorPaginationHelper {

  public static final Integer DEFAULT_RESULT_CAPACITY = 100;
  private static final Logger logger = LoggerFactory.getLogger(CursorPaginationHelper.class);

  private CursorPaginationHelper() {
  }

  public static Integer validatePageCount(Integer pgCount) {
    return validatePageCount(pgCount, DEFAULT_RESULT_CAPACITY);
  }

  public static Integer validatePageCount(Integer pgCount, Integer upperBound) {
    if (pgCount <= 0) {
      throw new InvalidClientRequestException("Invalid page count, [" + pgCount + "].");
    }

    if (pgCount > upperBound) {
      logger.warn("Query page count exceeds the default capacity, [{}], using default capacity instead", upperBound);
      return upperBound;
    }

    return pgCount;
  }

  public static <T extends IdEntity, R extends JpaRepository<T, Long> & JpaSpecificationExecutor<T>>
  List<T> fetchPagedResult(Specification<T> spec, R iDao, RestContextProxy ctxPxy, int limit, Boolean isForward) {
    return fetchPagedResult(spec, iDao, ctxPxy, limit, isForward, "id");
  }

  public static <T extends IdEntity, R extends JpaRepository<T, Long> & JpaSpecificationExecutor<T>>
  List<T> fetchPagedResult(Specification<T> spec, R iDao, RestContextProxy ctxPxy, int limit, Boolean isForward, String field) {
    int queryLimit = limit + 1;
    boolean _isForward = Optional.ofNullable(isForward).map(BooleanUtils::toBoolean).orElse(true);
    Sort sort = _isForward ? getDESCSort(field) : getASCSort(field);
    PageRequest pageable = PageRequest.of(0, queryLimit, sort);
    Page<T> page = iDao.findAll(spec, pageable);
    List<T> fetchedRecords = page.getContent();

    boolean hasMore = fetchedRecords.size() > limit;
    if (hasMore) {
      fetchedRecords = fetchedRecords.subList(0, limit);
    }

    if (_isForward) {
      logger.info("Cursor Pagination Query => Fetched [{}] records with [hasNextPage={}]", fetchedRecords.size(), hasMore);
      ctxPxy.cursorHasNextPage(hasMore);
    } else {
      logger.info("Cursor Pagination Query => Fetched [{}] records with [hasPreviousPage={}]", fetchedRecords.size(), hasMore);
      ctxPxy.cursorHasPreviousPage(hasMore);
    }

    return fetchedRecords;
  }

  private static Sort getASCSort(String field) {
    return Sort.by(Sort.Direction.ASC, field);
  }

  private static Sort getDESCSort(String field) {
    return Sort.by(Sort.Direction.DESC, field);
  }
}
