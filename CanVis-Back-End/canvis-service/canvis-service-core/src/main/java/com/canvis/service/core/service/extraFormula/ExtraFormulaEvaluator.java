package com.canvis.service.core.service.extraFormula;

import com.canvis.lib.utility.util.formula.CounterState;
import com.canvis.lib.utility.util.formula.FormulaEvaluator;
import com.canvis.lib.utility.util.formula.FormulaValidator;
import com.canvis.service.core.entity.dbcRule.DbcRuleEntity;
import com.canvis.service.core.entity.extraFormula.ExtraFormulaEntity;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Evaluates the extra formula attached to a DBC rule. NORMAL formulas are
 * stateless expressions over x (the DBC rule result). COUNTER formulas first
 * track wrap jumps on the unsigned raw value and then expose x, c (the signed
 * jump count) and span (2^bits * factor) to the expression.
 */
public final class ExtraFormulaEvaluator {

  private ExtraFormulaEvaluator() {
  }

  public static BigDecimal evaluate(
      ExtraFormulaEntity formula,
      DbcRuleEntity rule,
      BigDecimal x,
      BigInteger rawUnsigned,
      CounterState counterState) {
    if (formula == null) {
      throw new IllegalArgumentException("extra formula is required");
    }
    String type = formula.getFormulaType() == null
        ? ExtraFormulaValidator.TYPE_NORMAL
        : formula.getFormulaType().trim().toUpperCase(Locale.ROOT);
    if (ExtraFormulaValidator.TYPE_NORMAL.equals(type)) {
      return evaluateNormal(formula.getFormula(), x);
    }
    if (ExtraFormulaValidator.TYPE_COUNTER.equals(type)) {
      return evaluateCounter(formula.getFormula(), rule, formula.getCounterBits(),
          x, rawUnsigned, counterState);
    }
    throw new IllegalArgumentException("formulaType must be NORMAL or COUNTER");
  }

  public static BigDecimal evaluateNormal(String formula, BigDecimal x) {
    FormulaValidator.validateXFormula(formula);
    if (x == null) {
      throw new IllegalArgumentException("x value is required");
    }
    Map<String, BigDecimal> variables = new HashMap<>();
    variables.put("x", x);
    return FormulaEvaluator.evaluate(formula, variables);
  }

  public static BigDecimal evaluateCounter(
      String formula,
      DbcRuleEntity rule,
      Integer counterBits,
      BigDecimal x,
      BigInteger rawUnsigned,
      CounterState counterState) {
    FormulaValidator.validateCounterFormula(formula);
    if (rule == null) {
      throw new IllegalArgumentException("DBC rule is required for counter evaluation");
    }
    if (counterState == null) {
      throw new IllegalArgumentException("counter state is required");
    }
    if (x == null) {
      throw new IllegalArgumentException("x value is required");
    }
    int bits = counterBits != null ? counterBits : rule.getBitLength();
    BigInteger jumps = counterState.update(rawUnsigned, bits);
    BigDecimal factor = rule.getFactor() == null ? BigDecimal.ONE : rule.getFactor();
    BigDecimal span = new BigDecimal(BigInteger.ONE.shiftLeft(bits)).multiply(factor);
    Map<String, BigDecimal> variables = new HashMap<>();
    variables.put("x", x);
    variables.put("c", new BigDecimal(jumps));
    variables.put("span", span);
    return FormulaEvaluator.evaluate(formula, variables);
  }
}
