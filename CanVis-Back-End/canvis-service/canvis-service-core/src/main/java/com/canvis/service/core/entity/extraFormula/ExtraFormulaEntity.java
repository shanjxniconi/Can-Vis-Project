package com.canvis.service.core.entity.extraFormula;

import com.canvis.lib.utility.entity.BaseEntity;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

/**
 * Optional post-processing formula attached to one DBC signal rule. The rule is
 * referenced by its business UUID; the one-to-one relationship is enforced by
 * the unique RULE_UUID column.
 */
@Entity
@Table(name = "CV_EXTRA_FORMULA")
public class ExtraFormulaEntity extends BaseEntity {

  @Column(name = "RULE_UUID", nullable = false, length = 64)
  private String ruleUuid;

  @Column(name = "FORMULA_TYPE", nullable = false, length = 16)
  private String formulaType = "NORMAL";

  @Column(name = "COUNTER_BITS")
  private Integer counterBits;

  @Column(name = "FORMULA", nullable = false, length = 1024)
  private String formula;

  @Column(name = "DESCRIPTION", length = 500)
  private String description;

  public String getRuleUuid() {
    return ruleUuid;
  }

  public void setRuleUuid(String ruleUuid) {
    this.ruleUuid = ruleUuid;
  }

  public String getFormulaType() {
    return formulaType;
  }

  public void setFormulaType(String formulaType) {
    this.formulaType = formulaType;
  }

  public Integer getCounterBits() {
    return counterBits;
  }

  public void setCounterBits(Integer counterBits) {
    this.counterBits = counterBits;
  }

  public String getFormula() {
    return formula;
  }

  public void setFormula(String formula) {
    this.formula = formula;
  }

  public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }
}
