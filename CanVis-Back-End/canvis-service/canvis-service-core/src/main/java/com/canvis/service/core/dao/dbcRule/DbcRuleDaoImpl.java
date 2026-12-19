package com.canvis.service.core.dao.dbcRule;

import com.canvis.lib.spring.util.PageConvertor;
import com.canvis.lib.utility.dto.PageInfo;
import com.canvis.lib.utility.exception.DataNotFoundError;
import com.canvis.service.core.dto.dbcRule.DbcRuleQuery;
import com.canvis.service.core.entity.dbcRule.DbcRule;
import java.util.Collection;
import java.util.List;
import javax.persistence.criteria.Predicate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * Traditional DAO wrapper: the interface stays a Spring Data repository, the
 * implementation owns the reusable query composition and the not-found policy.
 */
@Repository
public class DbcRuleDaoImpl {

  private final IDbcRuleDao dao;

  public DbcRuleDaoImpl(IDbcRuleDao dao) {
    this.dao = dao;
  }

  public DbcRule save(DbcRule rule) {
    return dao.save(rule);
  }

  public List<DbcRule> saveAll(List<DbcRule> rules) {
    return dao.saveAll(rules);
  }

  public DbcRule findByUuid(String uuid) {
    return dao.findByUuid(uuid)
        .orElseThrow(() -> new DataNotFoundError("DBC rule not found: " + uuid));
  }

  public boolean exists(String brand, Integer canId, String ruleName) {
    return dao.existsByBrandAndCanIdAndRuleName(brand, canId, ruleName);
  }

  public boolean existsOther(String brand, Integer canId, String ruleName, String uuid) {
    return dao.existsByBrandAndCanIdAndRuleNameAndUuidNot(brand, canId, ruleName, uuid);
  }

  public List<DbcRule> findByImport(String brand, String importUuid) {
    return dao.findByBrandAndImportUuidOrderByMsgNameAscStartBitAsc(brand, importUuid);
  }

  @Transactional
  public int replaceModule(String brand, String msgName, Integer canId, List<DbcRule> rules) {
    int removed = dao.deleteByModule(brand, msgName, canId);
    dao.saveAll(rules);
    return removed;
  }

  /** getRules is a flat list; id ascending is the stable, insertion-order contract. */
  private static final Sort DEFAULT_SORT = Sort.by(Sort.Order.asc("id"));

  private Specification<DbcRule> specification(DbcRuleQuery query) {
    DbcRuleQuery criteria = query == null ? DbcRuleQuery.of() : query;
    return (root, q, cb) -> {
      Predicate predicate = cb.conjunction();
      if (StringUtils.hasText(criteria.brand())) {
        predicate = cb.and(predicate, cb.equal(root.get("brand"), criteria.brand().trim()));
      }
      if (StringUtils.hasText(criteria.msgName())) {
        predicate = cb.and(predicate,
            cb.like(cb.lower(root.get("msgName")), "%" + criteria.msgName().toLowerCase() + "%"));
      }
      if (criteria.canId() != null) {
        predicate = cb.and(predicate, cb.equal(root.get("canId"), criteria.canId()));
      }
      if (StringUtils.hasText(criteria.ruleName())) {
        predicate = cb.and(predicate,
            cb.like(cb.lower(root.get("ruleName")), "%" + criteria.ruleName().toLowerCase() + "%"));
      }
      if (StringUtils.hasText(criteria.transmitterName())) {
        predicate = cb.and(predicate,
            cb.like(cb.lower(root.get("transmitterName")),
                "%" + criteria.transmitterName().toLowerCase() + "%"));
      }
      return predicate;
    };
  }

  public List<DbcRule> list(DbcRuleQuery query) {
    return dao.findAll(specification(query), DEFAULT_SORT);
  }

  /**
   * Paged variant kept ready for the future GraphQL layer. The current REST API
   * returns the full filtered list, so nothing calls this method yet.
   */
  public PageInfo<?> page(DbcRuleQuery query, PageInfo<?> pageInfo) {
    PageInfo<?> source = pageInfo == null ? PageInfo.of().build() : pageInfo;
    return PageConvertor.convert(
        dao.findAll(specification(query),
            PageRequest.of(source.pageNum() - 1, source.pageSize(), DEFAULT_SORT)),
        source);
  }

  @Transactional
  public int delete(String uuid) {
    return dao.deleteByUuid(uuid);
  }

  @Transactional
  public int deleteBatch(Collection<String> uuids) {
    if (uuids == null || uuids.isEmpty()) {
      return 0;
    }
    return dao.deleteByUuidIn(uuids);
  }
}
