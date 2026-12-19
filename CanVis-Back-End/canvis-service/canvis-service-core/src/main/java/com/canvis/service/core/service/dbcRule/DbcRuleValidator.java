package com.canvis.service.core.service.dbcRule;

import com.canvis.lib.utility.util.JsonUtil;
import com.canvis.service.core.dto.dbcRule.DbcRuleRequest;
import com.fasterxml.jackson.core.type.TypeReference;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.util.StringUtils;

/** Field-level validation shared by upload and manual CRUD. */
public final class DbcRuleValidator {

  public static final int MAX_START_BIT = 511;
  public static final int MAX_BIT_LENGTH = 64;
  public static final int MAX_DLC = 64;
  public static final int MAX_CAN_ID = 0x1FFFFFFF;

  private DbcRuleValidator() {
  }

  public static String requireBrand(String brand) {
    if (!StringUtils.hasText(brand)) {
      throw new IllegalArgumentException("brand is required");
    }
    String trimmed = brand.trim();
    if (trimmed.length() > 64) {
      throw new IllegalArgumentException("brand must be at most 64 characters");
    }
    return trimmed;
  }

  public static void validate(DbcRuleRequest request) {
    if (request == null) {
      throw new IllegalArgumentException("rule is required");
    }
    requireBrand(request.brand());
    requireText(request.msgName(), "msgName", 128);
    requireText(request.ruleName(), "ruleName", 128);
    if (request.transmitterName() != null && request.transmitterName().length() > 128) {
      throw new IllegalArgumentException("transmitterName must be at most 128 characters");
    }
    requireRange(request.canId(), "canId", 0, MAX_CAN_ID);
    requireRange(request.msgDlc(), "msgDlc", 0, MAX_DLC);
    requireRange(request.startBit(), "startBit", 0, MAX_START_BIT);
    requireRange(request.bitLength(), "bitLength", 1, MAX_BIT_LENGTH);
    String byteOrder = request.byteOrder() == null ? "" : request.byteOrder().toUpperCase(Locale.ROOT);
    if (!"MOTOROLA".equals(byteOrder) && !"INTEL".equals(byteOrder)) {
      throw new IllegalArgumentException("byteOrder must be MOTOROLA or INTEL");
    }
    if (request.ruleUnit() != null && request.ruleUnit().length() > 128) {
      throw new IllegalArgumentException("ruleUnit must be at most 128 characters");
    }
    if (request.receivers() != null && request.receivers().length() > 500) {
      throw new IllegalArgumentException("receivers must be at most 500 characters");
    }
    if (request.ruleFormula() != null && request.ruleFormula().length() > 512) {
      throw new IllegalArgumentException("ruleFormula must be at most 512 characters");
    }
    if (StringUtils.hasText(request.valJson())) {
      if (request.valJson().getBytes(StandardCharsets.UTF_8).length > 65535) {
        throw new IllegalArgumentException("valJson must be at most 65535 bytes");
      }
      try {
        JsonUtil.parse(request.valJson(), new TypeReference<List<Map<String, Object>>>() { });
      } catch (RuntimeException e) {
        throw new IllegalArgumentException(
            "valJson must be a JSON array of {\"value\",\"text\"} objects");
      }
    }
  }

  public static BigDecimal factorOrOne(BigDecimal factor) {
    return factor == null ? BigDecimal.ONE : factor;
  }

  public static BigDecimal offsetOrZero(BigDecimal offset) {
    return offset == null ? BigDecimal.ZERO : offset;
  }

  public static String byteOrderOrThrow(String byteOrder) {
    return byteOrder.toUpperCase(Locale.ROOT);
  }

  private static void requireText(String value, String field, int maxLength) {
    if (!StringUtils.hasText(value)) {
      throw new IllegalArgumentException(field + " is required");
    }
    if (value.length() > maxLength) {
      throw new IllegalArgumentException(field + " must be at most " + maxLength + " characters");
    }
  }

  private static void requireRange(Integer value, String field, int min, int max) {
    if (value == null) {
      throw new IllegalArgumentException(field + " is required");
    }
    if (value < min || value > max) {
      throw new IllegalArgumentException(field + " must be between " + min + " and " + max);
    }
  }
}
