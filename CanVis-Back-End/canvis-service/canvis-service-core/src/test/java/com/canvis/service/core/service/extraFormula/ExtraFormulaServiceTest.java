package com.canvis.service.core.service.extraFormula;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.canvis.lib.utility.exception.DataNotFoundError;
import com.canvis.service.core.dao.dbcRule.DbcRuleDaoImpl;
import com.canvis.service.core.dao.extraFormula.ExtraFormulaDaoImpl;
import com.canvis.service.core.dto.extraFormula.ExtraFormulaDto;
import com.canvis.service.core.dto.extraFormula.ExtraFormulaRequest;
import com.canvis.service.core.entity.dbcRule.DbcRuleEntity;
import com.canvis.service.core.entity.extraFormula.ExtraFormulaEntity;
import java.util.Date;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ExtraFormulaServiceTest {

  @Mock
  private ExtraFormulaDaoImpl formulaDao;

  @Mock
  private DbcRuleDaoImpl ruleDao;

  @InjectMocks
  private ExtraFormulaService formulaService;

  @Test
  void createPersistsFormulaForExistingRule() {
    String ruleUuid = "rule-uuid";
    when(ruleDao.findByUuid(ruleUuid)).thenReturn(new DbcRuleEntity());
    when(formulaDao.existsByRuleUuid(ruleUuid)).thenReturn(false);
    when(formulaDao.save(any(ExtraFormulaEntity.class))).thenAnswer(invocation -> {
      ExtraFormulaEntity entity = invocation.getArgument(0);
      entity.setId(11L);
      entity.setUuid("formula-uuid");
      return entity;
    });

    ExtraFormulaDto dto = formulaService.create(
        ExtraFormulaRequest.of().ruleUuid(" " + ruleUuid + " ").formula(" x * 2 ")
            .description(" doubles ").build());

    assertEquals(11L, dto.id());
    assertEquals("formula-uuid", dto.uuid());
    assertEquals(ruleUuid, dto.ruleUuid());
    assertEquals("x * 2", dto.formula());
    assertEquals("doubles", dto.description());
    assertNotNull(dto.created());
  }

  @Test
  void createRejectsSecondFormulaForSameRule() {
    String ruleUuid = "rule-uuid";
    when(ruleDao.findByUuid(ruleUuid)).thenReturn(new DbcRuleEntity());
    when(formulaDao.existsByRuleUuid(ruleUuid)).thenReturn(true);

    IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
        () -> formulaService.create(new ExtraFormulaRequest(ruleUuid, "x", null)));

    assertTrue(error.getMessage().contains("already exists"));
    verify(formulaDao, never()).save(any());
  }

  @Test
  void createRejectsInvalidFormulaBeforeTouchingRepositories() {
    assertThrows(IllegalArgumentException.class,
        () -> formulaService.create(
            new ExtraFormulaRequest("rule-uuid", "x +", null)));

    verifyNoInteractions(ruleDao, formulaDao);
  }

  @Test
  void updateRejectsInvalidFormulaWithoutSaving() {
    ExtraFormulaEntity existing = new ExtraFormulaEntity();
    existing.setUuid("formula-uuid");
    existing.setRuleUuid("rule-uuid");
    existing.setFormula("old");
    when(formulaDao.findByUuid("formula-uuid")).thenReturn(existing);

    assertThrows(IllegalArgumentException.class,
        () -> formulaService.update("formula-uuid",
            new ExtraFormulaRequest(null, "x +", null)));

    verify(formulaDao, never()).save(any());
  }

  @Test
  void createRejectsMissingRule() {
    when(ruleDao.findByUuid("missing"))
        .thenThrow(new DataNotFoundError("DBC rule not found: missing"));

    assertThrows(DataNotFoundError.class,
        () -> formulaService.create(new ExtraFormulaRequest("missing", "x", null)));
    verify(formulaDao, never()).save(any());
  }

  @Test
  void updateKeepsOmittedFieldsAndRuleAssociation() {
    ExtraFormulaEntity existing = new ExtraFormulaEntity();
    existing.setId(5L);
    existing.setUuid("formula-uuid");
    existing.setRuleUuid("rule-uuid");
    existing.setFormula("old");
    existing.setDescription("old description");
    when(formulaDao.findByUuid("formula-uuid")).thenReturn(existing);
    when(formulaDao.save(existing)).thenReturn(existing);

    ExtraFormulaDto dto = formulaService.update("formula-uuid",
        ExtraFormulaRequest.of().formula(" x * 3 ").description("").build());

    assertEquals("rule-uuid", dto.ruleUuid());
    assertEquals("x * 3", dto.formula());
    assertEquals("old description", dto.description());
    assertNotNull(existing.getUpdated());
    verify(formulaDao).save(existing);
  }

  @Test
  void updateRejectsMovingFormulaToAnotherRule() {
    ExtraFormulaEntity existing = new ExtraFormulaEntity();
    existing.setUuid("formula-uuid");
    existing.setRuleUuid("rule-uuid");
    existing.setFormula("old");
    when(formulaDao.findByUuid("formula-uuid")).thenReturn(existing);

    IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
        () -> formulaService.update("formula-uuid",
            ExtraFormulaRequest.of().ruleUuid("other-rule").formula("x").build()));

    assertEquals("ruleUuid cannot be changed", error.getMessage());
    verify(formulaDao, never()).save(any());
  }

  @Test
  void getReturnsFormulaByRuleUuidAndDeleteReportsMissing() {
    ExtraFormulaEntity existing = new ExtraFormulaEntity();
    existing.setUuid("formula-uuid");
    existing.setRuleUuid("rule-uuid");
    existing.setFormula("x");
    when(formulaDao.findByRuleUuid("rule-uuid")).thenReturn(existing);
    when(formulaDao.deleteByUuid("missing")).thenReturn(0);

    ExtraFormulaDto dto = formulaService.getByRuleUuid("rule-uuid");
    assertEquals("formula-uuid", dto.uuid());
    assertEquals("rule-uuid", dto.ruleUuid());

    assertThrows(DataNotFoundError.class, () -> formulaService.delete("missing"));
    Date before = new Date();
    existing.setUpdated(before);
    assertNotNull(existing.getUpdated());
  }
  @Test
  void createPersistsCounterFormulaAndType() {
    String ruleUuid = "rule-uuid";
    when(ruleDao.findByUuid(ruleUuid)).thenReturn(new DbcRuleEntity());
    when(formulaDao.existsByRuleUuid(ruleUuid)).thenReturn(false);
    when(formulaDao.save(any(ExtraFormulaEntity.class))).thenAnswer(invocation -> {
      ExtraFormulaEntity entity = invocation.getArgument(0);
      return entity;
    });

    ExtraFormulaDto dto = formulaService.create(ExtraFormulaRequest.of()
        .ruleUuid(ruleUuid)
        .formulaType("counter")
        .counterBits(16)
        .formula(" x + c * span ")
        .build());

    assertEquals("COUNTER", dto.formulaType());
    assertEquals(16, dto.counterBits());
    assertEquals("x + c * span", dto.formula());
  }

  @Test
  void updateSwitchesTypeAndDropsCounterBitsForNormal() {
    ExtraFormulaEntity existing = new ExtraFormulaEntity();
    existing.setUuid("formula-uuid");
    existing.setRuleUuid("rule-uuid");
    existing.setFormulaType("COUNTER");
    existing.setCounterBits(16);
    existing.setFormula("x + c * span");
    when(formulaDao.findByUuid("formula-uuid")).thenReturn(existing);
    when(formulaDao.save(existing)).thenReturn(existing);

    ExtraFormulaDto dto = formulaService.update("formula-uuid",
        ExtraFormulaRequest.of().formulaType("NORMAL").formula(" x + 1 ").build());

    assertEquals("NORMAL", dto.formulaType());
    assertEquals(null, dto.counterBits());
    assertEquals("x + 1", dto.formula());
  }

}
