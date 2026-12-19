package com.canvis.service.core.dto.dbcRule;

import java.math.BigDecimal;
import java.util.Date;

/**
 * Business-layer representation of a DBC signal rule. Entities never leave the
 * DAO layer; controllers and services exchange this record.
 */
public record DbcRuleDto(
    Long id,
    String uuid,
    String brand,
    String importUuid,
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
    String valJson,
    Date created,
    Date updated) {

  public static Builder of() {
    return new Builder();
  }

  public static class Builder {

    private Long id;
    private String uuid;
    private String brand;
    private String importUuid;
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

    public Builder brand(String brand) {
      this.brand = brand;
      return this;
    }

    public Builder importUuid(String importUuid) {
      this.importUuid = importUuid;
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

    public Builder created(Date created) {
      this.created = created;
      return this;
    }

    public Builder updated(Date updated) {
      this.updated = updated;
      return this;
    }

    public DbcRuleDto build() {
      return new DbcRuleDto(id, uuid, brand, importUuid, msgName, transmitterName, msgDlc, canId,
          ruleName, startBit, bitLength, byteOrder, signed, factor, offsetValue, minValue, maxValue,
          ruleUnit, receivers, ruleFormula, valJson, created, updated);
    }
  }
}
