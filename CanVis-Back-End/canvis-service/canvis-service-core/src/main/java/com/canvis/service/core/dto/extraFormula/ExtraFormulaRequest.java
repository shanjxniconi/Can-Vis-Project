package com.canvis.service.core.dto.extraFormula;

/**
 * Request body for creating or updating an extra formula. Create requires
 * ruleUuid and formula; update only changes formula/description and rejects a
 * different ruleUuid so the rule association cannot be moved accidentally.
 */
public record ExtraFormulaRequest(
    String ruleUuid,
    String formulaType,
    Integer counterBits,
    String formula,
    String description) {

  /** Backwards-compatible constructor: omitted type means NORMAL. */
  public ExtraFormulaRequest(String ruleUuid, String formula, String description) {
    this(ruleUuid, null, null, formula, description);
  }

  public static Builder of() {
    return new Builder();
  }

  public static class Builder {

    private String ruleUuid;
    private String formulaType;
    private Integer counterBits;
    private String formula;
    private String description;

    public Builder ruleUuid(String ruleUuid) {
      this.ruleUuid = ruleUuid;
      return this;
    }

    public Builder formulaType(String formulaType) {
      this.formulaType = formulaType;
      return this;
    }

    public Builder counterBits(Integer counterBits) {
      this.counterBits = counterBits;
      return this;
    }

    public Builder formula(String formula) {
      this.formula = formula;
      return this;
    }

    public Builder description(String description) {
      this.description = description;
      return this;
    }

    public ExtraFormulaRequest build() {
      return new ExtraFormulaRequest(ruleUuid, formulaType, counterBits, formula, description);
    }
  }
}
