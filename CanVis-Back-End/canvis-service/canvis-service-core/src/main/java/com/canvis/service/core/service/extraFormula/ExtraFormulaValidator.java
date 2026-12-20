package com.canvis.service.core.service.extraFormula;

import com.canvis.lib.utility.util.formula.FormulaValidator;
import com.canvis.service.core.dto.extraFormula.ExtraFormulaRequest;
import java.util.Locale;
import org.springframework.util.StringUtils;

/** Field-level validation for CV_EXTRA_FORMULA. */
public final class ExtraFormulaValidator {

  public static final int MAX_RULE_UUID_LENGTH = 64;
  public static final int MAX_FORMULA_LENGTH = 1024;
  public static final int MAX_DESCRIPTION_LENGTH = 500;
  public static final int MAX_COUNTER_BITS = 64;
  public static final String TYPE_NORMAL = "NORMAL";
  public static final String TYPE_COUNTER = "COUNTER";

  private ExtraFormulaValidator() {
  }

  public static String requireRuleUuid(String ruleUuid) {
    if (!StringUtils.hasText(ruleUuid)) {
      throw new IllegalArgumentException("ruleUuid is required");
    }
    String trimmed = ruleUuid.trim();
    if (trimmed.length() > MAX_RULE_UUID_LENGTH) {
      throw new IllegalArgumentException(
          "ruleUuid must be at most " + MAX_RULE_UUID_LENGTH + " characters");
    }
    return trimmed;
  }

  /** Null/blank type uses {@code defaultType}; otherwise NORMAL/COUNTER only. */
  public static String normalizeFormulaType(String formulaType, String defaultType) {
    if (!StringUtils.hasText(formulaType)) {
      return StringUtils.hasText(defaultType) ? defaultType : TYPE_NORMAL;
    }
    String normalized = formulaType.trim().toUpperCase(Locale.ROOT);
    if (!TYPE_NORMAL.equals(normalized) && !TYPE_COUNTER.equals(normalized)) {
      throw new IllegalArgumentException("formulaType must be NORMAL or COUNTER");
    }
    return normalized;
  }

  public static Integer normalizeCounterBits(Integer counterBits, String formulaType) {
    if (TYPE_NORMAL.equals(formulaType)) {
      return null;
    }
    if (counterBits == null) {
      return null;
    }
    if (counterBits < 1 || counterBits > MAX_COUNTER_BITS) {
      throw new IllegalArgumentException(
          "counterBits must be between 1 and " + MAX_COUNTER_BITS);
    }
    return counterBits;
  }

  /** Validates a NORMAL x formula (kept for callers that do not specify a type). */
  public static String requireFormula(String formula) {
    return requireFormula(formula, TYPE_NORMAL);
  }

  public static String requireFormula(String formula, String formulaType) {
    if (!StringUtils.hasText(formula)) {
      throw new IllegalArgumentException("formula is required");
    }
    String trimmed = formula.trim();
    if (trimmed.length() > MAX_FORMULA_LENGTH) {
      throw new IllegalArgumentException(
          "formula must be at most " + MAX_FORMULA_LENGTH + " characters");
    }
    String type = normalizeFormulaType(formulaType, TYPE_NORMAL);
    if (TYPE_COUNTER.equals(type)) {
      FormulaValidator.validateCounterFormula(trimmed);
    } else {
      FormulaValidator.validateXFormula(trimmed);
    }
    return trimmed;
  }

  public static String normalizeDescription(String description) {
    if (description == null) {
      return null;
    }
    String trimmed = description.trim();
    if (trimmed.length() > MAX_DESCRIPTION_LENGTH) {
      throw new IllegalArgumentException(
          "description must be at most " + MAX_DESCRIPTION_LENGTH + " characters");
    }
    return trimmed.isEmpty() ? null : trimmed;
  }

  public static void validateCreate(ExtraFormulaRequest request) {
    if (request == null) {
      throw new IllegalArgumentException("request body is required");
    }
    requireRuleUuid(request.ruleUuid());
    String type = normalizeFormulaType(request.formulaType(), TYPE_NORMAL);
    requireFormula(request.formula(), type);
    normalizeCounterBits(request.counterBits(), type);
    normalizeDescription(request.description());
  }
}
