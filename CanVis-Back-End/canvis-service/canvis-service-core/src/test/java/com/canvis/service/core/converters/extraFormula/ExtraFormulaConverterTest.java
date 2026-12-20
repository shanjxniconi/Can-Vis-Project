package com.canvis.service.core.converters.extraFormula;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.canvis.service.core.dto.extraFormula.ExtraFormulaDto;
import com.canvis.service.core.dto.extraFormula.ExtraFormulaRequest;
import com.canvis.service.core.entity.extraFormula.ExtraFormulaEntity;
import java.util.Date;
import org.junit.jupiter.api.Test;

class ExtraFormulaConverterTest {

  @Test
  void mapsEntityToDto() {
    Date created = new Date(1000L);
    Date updated = new Date(2000L);
    ExtraFormulaEntity entity = new ExtraFormulaEntity();
    entity.setId(7L);
    entity.setUuid("formula-uuid");
    entity.setRuleUuid("rule-uuid");
    entity.setFormulaType("COUNTER");
    entity.setCounterBits(16);
    entity.setFormula("(x * 2)");
    entity.setDescription("doubles the value");
    entity.setCreated(created);
    entity.setUpdated(updated);

    ExtraFormulaDto dto = ExtraFormulaConverter.toDto(entity);

    assertEquals(7L, dto.id());
    assertEquals("formula-uuid", dto.uuid());
    assertEquals("rule-uuid", dto.ruleUuid());
    assertEquals("COUNTER", dto.formulaType());
    assertEquals(16, dto.counterBits());
    assertEquals("(x * 2)", dto.formula());
    assertEquals("doubles the value", dto.description());
    assertEquals(created, dto.created());
    assertEquals(updated, dto.updated());
  }

  @Test
  void appliesRequestToEntity() {
    ExtraFormulaEntity entity = new ExtraFormulaEntity();
    ExtraFormulaRequest request = ExtraFormulaRequest.of()
        .ruleUuid("rule-uuid")
        .formulaType("COUNTER")
        .counterBits(16)
        .formula("(x + 1)")
        .description("adds one")
        .build();

    ExtraFormulaConverter.apply(entity, request);

    assertEquals("rule-uuid", entity.getRuleUuid());
    assertEquals("COUNTER", entity.getFormulaType());
    assertEquals(16, entity.getCounterBits());
    assertEquals("(x + 1)", entity.getFormula());
    assertEquals("adds one", entity.getDescription());
  }
}
