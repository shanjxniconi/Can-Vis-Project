package com.canvis.service.core.dto.extraFormula;

import java.util.Date;

/** Business-layer view of one CV_EXTRA_FORMULA row. */
public record ExtraFormulaDto(
    Long id,
    String uuid,
    String ruleUuid,
    String formulaType,
    Integer counterBits,
    String formula,
    String description,
    Date created,
    Date updated) {

  public static Builder of() {
    return new Builder();
  }

  public static class Builder {

    private Long id;
    private String uuid;
    private String ruleUuid;
    private String formulaType;
    private Integer counterBits;
    private String formula;
    private String description;
    private Date created;
    private Date updated;

    public Builder id(Long id) {
      this.id = id;
      return this;
    }

    public Builder uuid(String uuid) {
      this.uuid = uuid;
      return this;
    }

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

    public Builder created(Date created) {
      this.created = created;
      return this;
    }

    public Builder updated(Date updated) {
      this.updated = updated;
      return this;
    }

    public ExtraFormulaDto build() {
      return new ExtraFormulaDto(id, uuid, ruleUuid, formulaType, counterBits, formula, description, created, updated);
    }
  }
}
