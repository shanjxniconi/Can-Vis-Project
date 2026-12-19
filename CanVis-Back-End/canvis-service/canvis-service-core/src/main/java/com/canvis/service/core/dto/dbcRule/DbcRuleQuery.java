package com.canvis.service.core.dto.dbcRule;

/** Criteria for GET /dbc/getRules. All fields are optional. */
public record DbcRuleQuery(
    String brand,
    String msgName,
    Integer canId,
    String ruleName,
    String transmitterName) {

  public static DbcRuleQuery of() {
    return new DbcRuleQuery(null, null, null, null, null);
  }
}
