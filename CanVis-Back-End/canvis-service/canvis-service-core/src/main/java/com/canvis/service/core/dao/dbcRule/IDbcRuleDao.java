package com.canvis.service.core.dao.dbcRule;

import com.canvis.service.core.entity.dbcRule.DbcRuleEntity;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface IDbcRuleDao extends JpaRepository<DbcRuleEntity, Long>, JpaSpecificationExecutor<DbcRuleEntity> {

  Optional<DbcRuleEntity> findByUuid(String uuid);

  List<DbcRuleEntity> findByBrandAndImportUuidOrderByMsgNameAscStartBitAsc(String brand, String importUuid);

  boolean existsByBrandAndCanIdAndRuleName(String brand, Integer canId, String ruleName);

  boolean existsByBrandAndCanIdAndRuleNameAndUuidNot(String brand, Integer canId, String ruleName,
                                                     String uuid);

  List<DbcRuleEntity> findByBrandAndCanIdOrderByRuleNameAsc(String brand, Integer canId);

  int deleteByUuid(String uuid);

  int deleteByUuidIn(Collection<String> uuids);
}
