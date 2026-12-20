package com.canvis.service.core.service.extraFormula;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.canvis.service.core.dto.extraFormula.ExtraFormulaRequest;
import org.junit.jupiter.api.Test;

class ExtraFormulaValidatorTest {

  @Test
  void validatesAndTrimsFields() {
    String ruleUuid = ExtraFormulaValidator.requireRuleUuid("  rule-1  ");
    String formula = ExtraFormulaValidator.requireFormula("  x / 2  ");
    String description = ExtraFormulaValidator.normalizeDescription("  steering angle  ");

    assertEquals("rule-1", ruleUuid);
    assertEquals("x / 2", formula);
    assertEquals("steering angle", description);
  }

  @Test
  void rejectsFormulaThatIsNotValidArithmetic() {
    assertThrows(IllegalArgumentException.class,
        () -> ExtraFormulaValidator.requireFormula("x +"));
    assertThrows(IllegalArgumentException.class,
        () -> ExtraFormulaValidator.requireFormula("<script>alert(1)</script>"));
    assertThrows(IllegalArgumentException.class,
        () -> ExtraFormulaValidator.requireFormula("x.toString"));
    assertThrows(IllegalArgumentException.class,
        () -> ExtraFormulaValidator.requireFormula("value * 2"));
    assertThrows(IllegalArgumentException.class,
        () -> ExtraFormulaValidator.requireFormula("1 + 2"));
  }

  @Test
  void blankDescriptionBecomesNull() {
    assertNull(ExtraFormulaValidator.normalizeDescription("   "));
    assertNull(ExtraFormulaValidator.normalizeDescription(null));
  }

  @Test
  void rejectsMissingRequiredFields() {
    assertThrows(IllegalArgumentException.class, () -> ExtraFormulaValidator.requireRuleUuid(" "));
    assertThrows(IllegalArgumentException.class, () -> ExtraFormulaValidator.requireFormula(null));
    assertThrows(IllegalArgumentException.class,
        () -> ExtraFormulaValidator.validateCreate(new ExtraFormulaRequest("rule-1", " ", null)));
  }

  @Test
  void rejectsFieldsLongerThanColumnLimits() {
    assertThrows(IllegalArgumentException.class,
        () -> ExtraFormulaValidator.requireRuleUuid("r".repeat(65)));
    assertThrows(IllegalArgumentException.class,
        () -> ExtraFormulaValidator.requireFormula("f".repeat(1025)));
    assertThrows(IllegalArgumentException.class,
        () -> ExtraFormulaValidator.normalizeDescription("d".repeat(501)));
    assertThrows(IllegalArgumentException.class,
        () -> ExtraFormulaValidator.validateCreate(null));
  }
  @Test
  void validatesCounterFormulaAndCounterBits() {
    String formula = ExtraFormulaValidator.requireFormula("x + c * span", "counter");
    assertEquals("x + c * span", formula);
    assertEquals("COUNTER", ExtraFormulaValidator.normalizeFormulaType(" counter ", null));
    assertEquals(16, ExtraFormulaValidator.normalizeCounterBits(16, "COUNTER"));
    assertNull(ExtraFormulaValidator.normalizeCounterBits(16, "NORMAL"));
    assertThrows(IllegalArgumentException.class,
        () -> ExtraFormulaValidator.normalizeFormulaType("OTHER", null));
    assertThrows(IllegalArgumentException.class,
        () -> ExtraFormulaValidator.normalizeCounterBits(65, "COUNTER"));
    assertThrows(IllegalArgumentException.class,
        () -> ExtraFormulaValidator.requireFormula("c", "NORMAL"));
  }

  @Test
  void rejectsCounterFormulaWithinvalidVariables() {
    assertThrows(IllegalArgumentException.class,
        () -> ExtraFormulaValidator.requireFormula("y + c", "COUNTER"));
    assertThrows(IllegalArgumentException.class,
        () -> ExtraFormulaValidator.requireFormula("1 + 2", "COUNTER"));
  }

}
