package com.canvis.service.core.dto.dbcRule;

import java.math.BigDecimal;

/**
 * Input of the manual add/update endpoints. The update uuid comes from the
 * path; the optional body uuid must match it when present;
 * importUuid and audit fields are never accepted from a client.
 */
public record DbcRuleRequest(
    String uuid,
    String brand,
    String msgName,
    String transmitterName,
    Integer msgDlc,
    Integer canId,
    String ruleName,
    Integer startBit,
    Integer bitLength,
    String byteOrder,
    Boolean signed,
    BigDecimal factor,
    BigDecimal offsetValue,
    BigDecimal minValue,
    BigDecimal maxValue,
    String ruleUnit,
    String receivers,
    String ruleFormula,
    String valJson) {

  public static Builder of() {
    return new Builder();
  }

  public static class Builder {

    private String uuid;
    private String brand;
    private String msgName;
    private String transmitterName;
    private Integer msgDlc;
    private Integer canId;
    private String ruleName;
    private Integer startBit;
    private Integer bitLength;
    private String byteOrder;
    private Boolean signed;
    private BigDecimal factor;
    private BigDecimal offsetValue;
    private BigDecimal minValue;
    private BigDecimal maxValue;
    private String ruleUnit;
    private String receivers;
    private String ruleFormula;
    private String valJson;

    public Builder uuid(String uuid) {
      this.uuid = uuid;
      return this;
    }

    public Builder brand(String brand) {
      this.brand = brand;
      return this;
    }

    public Builder msgName(String msgName) {
      this.msgName = msgName;
      return this;
    }

    public Builder transmitterName(String transmitterName) {
      this.transmitterName = transmitterName;
      return this;
    }

    public Builder msgDlc(Integer msgDlc) {
      this.msgDlc = msgDlc;
      return this;
    }

    public Builder canId(Integer canId) {
      this.canId = canId;
      return this;
    }

    public Builder ruleName(String ruleName) {
      this.ruleName = ruleName;
      return this;
    }

    public Builder startBit(Integer startBit) {
      this.startBit = startBit;
      return this;
    }

    public Builder bitLength(Integer bitLength) {
      this.bitLength = bitLength;
      return this;
    }

    public Builder byteOrder(String byteOrder) {
      this.byteOrder = byteOrder;
      return this;
    }

    public Builder signed(Boolean signed) {
      this.signed = signed;
      return this;
    }

    public Builder factor(BigDecimal factor) {
      this.factor = factor;
      return this;
    }

    public Builder offsetValue(BigDecimal offsetValue) {
      this.offsetValue = offsetValue;
      return this;
    }

    public Builder minValue(BigDecimal minValue) {
      this.minValue = minValue;
      return this;
    }

    public Builder maxValue(BigDecimal maxValue) {
      this.maxValue = maxValue;
      return this;
    }

    public Builder ruleUnit(String ruleUnit) {
      this.ruleUnit = ruleUnit;
      return this;
    }

    public Builder receivers(String receivers) {
      this.receivers = receivers;
      return this;
    }

    public Builder ruleFormula(String ruleFormula) {
      this.ruleFormula = ruleFormula;
      return this;
    }

    public Builder valJson(String valJson) {
      this.valJson = valJson;
      return this;
    }

    public DbcRuleRequest build() {
      return new DbcRuleRequest(uuid, brand, msgName, transmitterName, msgDlc, canId, ruleName,
          startBit, bitLength, byteOrder, signed, factor, offsetValue, minValue, maxValue, ruleUnit,
          receivers, ruleFormula, valJson);
    }
  }
}
