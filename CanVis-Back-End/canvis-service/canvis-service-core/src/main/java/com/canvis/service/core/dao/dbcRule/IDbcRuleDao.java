package com.canvis.service.core.dao.dbcRule;

import com.canvis.service.core.entity.dbcRule.DbcRule;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface IDbcRuleDao extends JpaRepository<DbcRule, Long>, JpaSpecificationExecutor<DbcRule> {

  Optional<DbcRule> findByUuid(String uuid);

  List<DbcRule> findByBrandAndImportUuidOrderByMsgNameAscStartBitAsc(String brand, String importUuid);

  boolean existsByBrandAndCanIdAndRuleName(String brand, Integer canId, String ruleName);

  boolean existsByBrandAndCanIdAndRuleNameAndUuidNot(String brand, Integer canId, String ruleName,
                                                     String uuid);

  @Modifying
  @Query("delete from DbcRule r where r.brand = :brand and r.msgName = :msgName and r.canId = :canId")
  int deleteByModule(@Param("brand") String brand, @Param("msgName") String msgName,
                     @Param("canId") Integer canId);

  int deleteByUuid(String uuid);

  int deleteByUuidIn(Collection<String> uuids);
}
