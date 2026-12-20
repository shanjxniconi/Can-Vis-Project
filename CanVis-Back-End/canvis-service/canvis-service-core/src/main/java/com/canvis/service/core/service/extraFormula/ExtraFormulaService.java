package com.canvis.service.core.service.extraFormula;

import com.canvis.lib.utility.exception.DataNotFoundError;
import com.canvis.service.core.converters.extraFormula.ExtraFormulaConverter;
import com.canvis.service.core.dao.dbcRule.DbcRuleDaoImpl;
import com.canvis.service.core.dao.extraFormula.ExtraFormulaDaoImpl;
import com.canvis.service.core.dto.extraFormula.ExtraFormulaDto;
import com.canvis.service.core.dto.extraFormula.ExtraFormulaRequest;
import com.canvis.service.core.entity.extraFormula.ExtraFormulaEntity;
import java.util.Date;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/** CRUD service for one-to-one extra formulas attached to DBC rules. */
@Service
public class ExtraFormulaService {

  private final ExtraFormulaDaoImpl formulaDao;
  private final DbcRuleDaoImpl ruleDao;

  public ExtraFormulaService(ExtraFormulaDaoImpl formulaDao, DbcRuleDaoImpl ruleDao) {
    this.formulaDao = formulaDao;
    this.ruleDao = ruleDao;
  }

  @Transactional
  public ExtraFormulaDto create(ExtraFormulaRequest request) {
    ExtraFormulaValidator.validateCreate(request);
    String ruleUuid = ExtraFormulaValidator.requireRuleUuid(request.ruleUuid());
    ruleDao.findByUuid(ruleUuid);
    if (formulaDao.existsByRuleUuid(ruleUuid)) {
      throw new IllegalArgumentException("extra formula already exists for rule: " + ruleUuid);
    }
    String type = ExtraFormulaValidator.normalizeFormulaType(
        request.formulaType(), ExtraFormulaValidator.TYPE_NORMAL);
    ExtraFormulaEntity entity = new ExtraFormulaEntity();
    entity.setCommonProperties();
    ExtraFormulaConverter.apply(entity, normalized(request, ruleUuid, type));
    return ExtraFormulaConverter.toDto(formulaDao.save(entity));
  }

  public ExtraFormulaDto getByUuid(String uuid) {
    if (!StringUtils.hasText(uuid)) {
      throw new IllegalArgumentException("uuid is required");
    }
    return ExtraFormulaConverter.toDto(formulaDao.findByUuid(uuid));
  }

  public ExtraFormulaDto getByRuleUuid(String ruleUuid) {
    String scopedRuleUuid = ExtraFormulaValidator.requireRuleUuid(ruleUuid);
    return ExtraFormulaConverter.toDto(formulaDao.findByRuleUuid(scopedRuleUuid));
  }

  @Transactional
  public ExtraFormulaDto update(String uuid, ExtraFormulaRequest request) {
    if (!StringUtils.hasText(uuid)) {
      throw new IllegalArgumentException("uuid is required for update");
    }
    if (request == null) {
      throw new IllegalArgumentException("request body is required for update");
    }
    ExtraFormulaEntity entity = formulaDao.findByUuid(uuid);
    if (StringUtils.hasText(request.ruleUuid())
        && !request.ruleUuid().trim().equals(entity.getRuleUuid())) {
      throw new IllegalArgumentException("ruleUuid cannot be changed");
    }
    String oldType = ExtraFormulaValidator.normalizeFormulaType(
        entity.getFormulaType(), ExtraFormulaValidator.TYPE_NORMAL);
    String type = StringUtils.hasText(request.formulaType())
        ? ExtraFormulaValidator.normalizeFormulaType(request.formulaType(), oldType) : oldType;
    String formula = StringUtils.hasText(request.formula())
        ? request.formula().trim() : entity.getFormula();
    String description = StringUtils.hasText(request.description())
        ? request.description().trim() : entity.getDescription();
    Integer counterBits;
    if (ExtraFormulaValidator.TYPE_NORMAL.equals(type)) {
      counterBits = null;
    } else if (request.counterBits() != null) {
      counterBits = ExtraFormulaValidator.normalizeCounterBits(request.counterBits(), type);
    } else {
      counterBits = ExtraFormulaValidator.TYPE_COUNTER.equals(oldType)
          ? entity.getCounterBits() : null;
    }
    ExtraFormulaRequest merged = ExtraFormulaRequest.of()
        .ruleUuid(entity.getRuleUuid())
        .formulaType(type)
        .counterBits(counterBits)
        .formula(formula)
        .description(description)
        .build();
    ExtraFormulaValidator.validateCreate(merged);
    ExtraFormulaConverter.apply(entity, normalized(merged, entity.getRuleUuid(), type));
    entity.setUpdated(new Date());
    return ExtraFormulaConverter.toDto(formulaDao.save(entity));
  }

  @Transactional
  public void delete(String uuid) {
    if (!StringUtils.hasText(uuid)) {
      throw new IllegalArgumentException("uuid is required");
    }
    int deleted = formulaDao.deleteByUuid(uuid);
    if (deleted == 0) {
      throw new DataNotFoundError("Extra formula not found: " + uuid);
    }
  }

  private static ExtraFormulaRequest normalized(
      ExtraFormulaRequest request, String ruleUuid, String formulaType) {
    String type = ExtraFormulaValidator.normalizeFormulaType(
        formulaType, ExtraFormulaValidator.TYPE_NORMAL);
    return ExtraFormulaRequest.of()
        .ruleUuid(ExtraFormulaValidator.requireRuleUuid(ruleUuid))
        .formulaType(type)
        .counterBits(ExtraFormulaValidator.normalizeCounterBits(request.counterBits(), type))
        .formula(ExtraFormulaValidator.requireFormula(request.formula(), type))
        .description(ExtraFormulaValidator.normalizeDescription(request.description()))
        .build();
  }
}
