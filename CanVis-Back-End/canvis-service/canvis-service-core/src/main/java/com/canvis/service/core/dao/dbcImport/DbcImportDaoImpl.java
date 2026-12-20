package com.canvis.service.core.dao.dbcImport;

import com.canvis.lib.spring.util.PageConvertor;
import com.canvis.lib.utility.dto.PageInfo;
import com.canvis.service.core.entity.dbcImport.DbcImportEntity;
import java.util.Optional;
import javax.persistence.criteria.Predicate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

@Repository
public class DbcImportDaoImpl {

  private final IDbcImportDao dao;

  public DbcImportDaoImpl(IDbcImportDao dao) {
    this.dao = dao;
  }

  public DbcImportEntity save(DbcImportEntity dbcImport) {
    return dao.save(dbcImport);
  }

  public Optional<DbcImportEntity> findByBrandAndFileHash(String brand, String fileHash) {
    return dao.findByBrandAndFileHash(brand, fileHash);
  }

  public PageInfo<?> page(String brand, PageInfo<?> pageInfo) {
    PageInfo<?> source = pageInfo == null ? PageInfo.of().build() : pageInfo;
    Specification<DbcImportEntity> spec = (root, q, cb) -> {
      Predicate predicate = cb.conjunction();
      if (StringUtils.hasText(brand)) {
        predicate = cb.and(predicate, cb.equal(root.get("brand"), brand.trim()));
      }
      return predicate;
    };
    Sort sort = Sort.by(Sort.Order.desc("importedAt"));
    return PageConvertor.convert(
        dao.findAll(spec, PageRequest.of(source.pageNum() - 1, source.pageSize(), sort)), source);
  }
}
