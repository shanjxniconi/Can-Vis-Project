package com.canvis.lib.utility.util.formula;

import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;

class FormulaValidatorTest {

  @Test
  void acceptsArithmeticAndWhitelistedFunctions() {
    List<String> valid = List.of(
        "value",
        "value * 2",
        "(value + 1) * 2",
        "abs(value - 1)",
        "min(a, b, 3.5)",
        "1.5e-3 * value",
        ".5 + value",
        "pow(value, 2) + sqrt(16)",
        "max(1, 2, 3, 4)",
        "((value))",
        "\tvalue\t+\t1\t");

    for (String formula : valid) {
      FormulaValidator.validate(formula);
    }
  }

  @Test
  void rejectsMalformedExpressionsAndInjectionPayloads() {
    List<String> invalid = List.of(
        "value +",
        "+ * 2",
        "(value + 1",
        "value + 1)",
        "value[0]",
        "__proto__.polluted",
        "constructor.constructor(\"x\")",
        "<script>alert(1)</script>",
        "value; drop table CV_DBC_RULE",
        "eval(1)",
        "foo(value)",
        "abs()",
        "abs(1, 2)",
        "min(1)",
        "1.",
        "1e",
        "1e+",
        "value\n+1",
        "value & 1",
        "value == 1",
        "value // 2",
        "/* comment */ 1",
        "value + (1 * 2",
        "()",
        "value, 1",
        "1 + * 2",
        "value.toString",
        "$value",
        "`1`");

    for (String formula : invalid) {
      assertThrows(IllegalArgumentException.class, () -> FormulaValidator.validate(formula),
          "formula should be rejected: " + formula);
    }
  }

  @Test
  void rejectsBlankAndOversizedInputs() {
    assertThrows(IllegalArgumentException.class, () -> FormulaValidator.validate(null));
    assertThrows(IllegalArgumentException.class, () -> FormulaValidator.validate("   "));
    assertThrows(IllegalArgumentException.class,
        () -> FormulaValidator.validate("1" + "0".repeat(1024)));
  }

  @Test
  void rejectsReservedVariableNamesAndUnsupportedFunctions() {
    assertThrows(IllegalArgumentException.class, () -> FormulaValidator.validate("window + 1"));
    assertThrows(IllegalArgumentException.class, () -> FormulaValidator.validate("__proto__"));
    assertThrows(IllegalArgumentException.class, () -> FormulaValidator.validate("constructor"));
    assertThrows(IllegalArgumentException.class, () -> FormulaValidator.validate("Function(1)"));
    assertThrows(IllegalArgumentException.class, () -> FormulaValidator.validate("random()"));
  }

  @Test
  void reportsUnsupportedFunctionAndArity() {
    IllegalArgumentException unsupported = assertThrows(IllegalArgumentException.class,
        () -> FormulaValidator.validate("sqrtValue(1)"));
    org.junit.jupiter.api.Assertions.assertTrue(
        unsupported.getMessage().contains("unsupported function"));

    IllegalArgumentException arity = assertThrows(IllegalArgumentException.class,
        () -> FormulaValidator.validate("abs(1, 2)"));
    org.junit.jupiter.api.Assertions.assertTrue(arity.getMessage().contains("expects 1 arguments"));
  }

  @Test
  void acceptsXFormulas() {
    List<String> valid = List.of(
        "x",
        " x * 2",
        "2 * x",
        "(x + 1) * 2",
        "x / 3.6",
        "x * (1 + 2)",
        "x + abs(x - 1)",
        "abs(x)",
        "\tx\t+\t1\t");

    for (String formula : valid) {
      FormulaValidator.validateXFormula(formula);
    }
  }

  @Test
  void rejectsXFormulasWithoutXOrUsingOtherVariables() {
    List<String> invalid = List.of(
        "1 + 2",
        "abs(1)",
        "y * 2",
        "x + y",
        "X * 2",
        "x2 + 1",
        "value * 2",
        "x +",
        "x + window",
        "x + foo(1)");

    for (String formula : invalid) {
      assertThrows(IllegalArgumentException.class,
          () -> FormulaValidator.validateXFormula(formula),
          "formula should be rejected: " + formula);
    }
  }

  @Test
  void rejectsDeeplyNestedExpressions() {
    String formula = "(".repeat(65) + "value" + ")".repeat(65);
    IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
        () -> FormulaValidator.validate(formula));
    org.junit.jupiter.api.Assertions.assertTrue(error.getMessage().contains("nested too deeply"));
  }
  @Test
  void acceptsCounterFormulasUsingXCountAndSpan() {
    List<String> valid = List.of(
        "c",
        "span",
        "x + c * span",
        "2 * x + c * span",
        "abs(c) + span / 2",
        "c * 2 + x");

    for (String formula : valid) {
      FormulaValidator.validateCounterFormula(formula);
    }
  }

  @Test
  void rejectsCounterFormulasWithOtherVariablesOrNoVariables() {
    List<String> invalid = List.of(
        "1 + 2",
        "abs(1)",
        "y * 2",
        "x + y",
        "c + value",
        "x + foo(1)",
        "x +",
        "c.toString");

    for (String formula : invalid) {
      assertThrows(IllegalArgumentException.class,
          () -> FormulaValidator.validateCounterFormula(formula),
          "formula should be rejected: " + formula);
    }
  }

}
