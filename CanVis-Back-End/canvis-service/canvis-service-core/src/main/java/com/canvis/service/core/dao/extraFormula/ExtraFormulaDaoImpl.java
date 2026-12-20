package com.canvis.service.core.dao.extraFormula;

import com.canvis.lib.utility.exception.DataNotFoundError;
import com.canvis.service.core.entity.extraFormula.ExtraFormulaEntity;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** Traditional DAO wrapper around the Spring Data repository. */
@Repository
public class ExtraFormulaDaoImpl {

  private final IExtraFormulaDao dao;

  public ExtraFormulaDaoImpl(IExtraFormulaDao dao) {
    this.dao = dao;
  }

  public ExtraFormulaEntity save(ExtraFormulaEntity entity) {
    return dao.save(entity);
  }

  public ExtraFormulaEntity findByUuid(String uuid) {
    return dao.findByUuid(uuid)
        .orElseThrow(() -> new DataNotFoundError("Extra formula not found: " + uuid));
  }

  public ExtraFormulaEntity findByRuleUuid(String ruleUuid) {
    return dao.findByRuleUuid(ruleUuid)
        .orElseThrow(() -> new DataNotFoundError("Extra formula not found for rule: " + ruleUuid));
  }

  public boolean existsByRuleUuid(String ruleUuid) {
    return dao.existsByRuleUuid(ruleUuid);
  }

  @Transactional
  public int deleteByUuid(String uuid) {
    return dao.deleteByUuid(uuid);
  }
}
