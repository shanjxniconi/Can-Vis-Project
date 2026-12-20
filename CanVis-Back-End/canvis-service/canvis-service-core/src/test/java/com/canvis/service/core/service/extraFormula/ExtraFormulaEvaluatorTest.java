package com.canvis.service.core.service.extraFormula;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.canvis.lib.utility.util.formula.CounterState;
import com.canvis.service.core.entity.dbcRule.DbcRuleEntity;
import com.canvis.service.core.entity.extraFormula.ExtraFormulaEntity;
import java.math.BigDecimal;
import java.math.BigInteger;
import org.junit.jupiter.api.Test;

class ExtraFormulaEvaluatorTest {

  @Test
  void evaluatesNormalFormulaOverX() {
    ExtraFormulaEntity formula = formula("NORMAL", null, "x * 2");
    assertEquals(0, new BigDecimal("6").compareTo(
        ExtraFormulaEvaluator.evaluate(formula, new DbcRuleEntity(),
            new BigDecimal("3"), null, null)));
  }

  @Test
  void evaluatesCounterFormulaWithSignedWraps() {
    DbcRuleEntity rule = new DbcRuleEntity();
    rule.setBitLength(16);
    rule.setFactor(new BigDecimal("0.1"));
    ExtraFormulaEntity formula = formula("COUNTER", 16, "x + c * span");
    CounterState state = new CounterState();

    assertEquals(0, new BigDecimal("6553.5").compareTo(ExtraFormulaEvaluator.evaluate(
        formula, rule, new BigDecimal("6553.5"), BigInteger.valueOf(65535), state)));

    BigDecimal wrapped = ExtraFormulaEvaluator.evaluate(
        formula, rule, new BigDecimal("0"), BigInteger.ZERO, state);
    assertEquals(0, new BigDecimal("6553.6").compareTo(wrapped));

    BigDecimal afterWrap = ExtraFormulaEvaluator.evaluate(
        formula, rule, new BigDecimal("0.1"), BigInteger.ONE, state);
    assertEquals(0, new BigDecimal("6553.7").compareTo(afterWrap));
  }

  @Test
  void countOnlyFormulaAndCounterBitsOverride() {
    DbcRuleEntity rule = new DbcRuleEntity();
    rule.setBitLength(16);
    rule.setFactor(BigDecimal.ONE);
    ExtraFormulaEntity formula = formula("COUNTER", 8, "c");
    CounterState state = new CounterState();
    state.update(BigInteger.valueOf(255), 8);
    assertEquals(0, BigDecimal.ONE.compareTo(ExtraFormulaEvaluator.evaluate(
        formula, rule, BigDecimal.ZERO, BigInteger.ZERO, state)));
  }

  @Test
  void rejectsCounterFormulaVariablesNotAllowed() {
    assertThrows(IllegalArgumentException.class,
        () -> ExtraFormulaEvaluator.evaluateCounter(
            "y + c", new DbcRuleEntity(), 16,
            BigDecimal.ONE, BigInteger.ZERO, new CounterState()));
  }

  private static ExtraFormulaEntity formula(String type, Integer bits, String expression) {
    ExtraFormulaEntity formula = new ExtraFormulaEntity();
    formula.setFormulaType(type);
    formula.setCounterBits(bits);
    formula.setFormula(expression);
    return formula;
  }
}
