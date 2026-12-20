package com.canvis.service.core.dao.extraFormula;

import com.canvis.service.core.entity.extraFormula.ExtraFormulaEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IExtraFormulaDao extends JpaRepository<ExtraFormulaEntity, Long> {

  Optional<ExtraFormulaEntity> findByUuid(String uuid);

  Optional<ExtraFormulaEntity> findByRuleUuid(String ruleUuid);

  boolean existsByRuleUuid(String ruleUuid);

  int deleteByUuid(String uuid);
}
