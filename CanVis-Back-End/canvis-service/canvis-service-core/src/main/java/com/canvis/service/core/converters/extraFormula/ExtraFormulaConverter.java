package com.canvis.service.core.converters.extraFormula;

import com.canvis.service.core.dto.extraFormula.ExtraFormulaDto;
import com.canvis.service.core.dto.extraFormula.ExtraFormulaRequest;
import com.canvis.service.core.entity.extraFormula.ExtraFormulaEntity;

/** Entity <-> DTO mapping for CV_EXTRA_FORMULA. */
public final class ExtraFormulaConverter {

  private ExtraFormulaConverter() {
  }

  public static ExtraFormulaDto toDto(ExtraFormulaEntity entity) {
    if (entity == null) {
      return null;
    }
    return ExtraFormulaDto.of()
        .id(entity.getId())
        .uuid(entity.getUuid())
        .ruleUuid(entity.getRuleUuid())
        .formulaType(entity.getFormulaType())
        .counterBits(entity.getCounterBits())
        .formula(entity.getFormula())
        .description(entity.getDescription())
        .created(entity.getCreated())
        .updated(entity.getUpdated())
        .build();
  }

  public static void apply(ExtraFormulaEntity entity, ExtraFormulaRequest request) {
    entity.setRuleUuid(request.ruleUuid());
    entity.setFormulaType(request.formulaType());
    entity.setCounterBits(request.counterBits());
    entity.setFormula(request.formula());
    entity.setDescription(request.description());
  }
}
