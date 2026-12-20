package com.canvis.lib.utility.util.formula;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.util.Map;
import org.junit.jupiter.api.Test;

class FormulaEvaluatorTest {

  @Test
  void evaluatesArithmeticAndWhitelistedFunctions() {
    BigDecimal x = new BigDecimal("4");
    assertEquals(0, new BigDecimal("11").compareTo(
        FormulaEvaluator.evaluate("2 * x + abs(-3)", Map.of("x", x))));
    assertEquals(0, new BigDecimal("2").compareTo(
        FormulaEvaluator.evaluate("sqrt(pow(x, 2)) / 2", Map.of("x", x))));
    assertEquals(0, new BigDecimal("8").compareTo(
        FormulaEvaluator.evaluate("max(x, 8) + min(0, 1)", Map.of("x", x))));
  }

  @Test
  void resolvesCounterVariables() {
    Map<String, BigDecimal> variables = Map.of(
        "x", new BigDecimal("100"),
        "c", new BigDecimal("2"),
        "span", new BigDecimal("6553.6"));
    BigDecimal result = FormulaEvaluator.evaluate("x + c * span", variables);
    assertEquals(0, new BigDecimal("13207.2").compareTo(result));
  }

  @Test
  void rejectsUnknownVariablesAndDivisionByZero() {
    assertThrows(IllegalArgumentException.class,
        () -> FormulaEvaluator.evaluate("x + y", Map.of("x", BigDecimal.ONE)));
    assertThrows(IllegalArgumentException.class,
        () -> FormulaEvaluator.evaluate("x / 0", Map.of("x", BigDecimal.ONE)));
  }
}
