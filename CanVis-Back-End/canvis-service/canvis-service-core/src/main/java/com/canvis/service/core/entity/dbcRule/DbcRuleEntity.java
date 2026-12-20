package com.canvis.service.core.entity.dbcRule;

import com.canvis.lib.utility.entity.BaseEntity;
import java.math.BigDecimal;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

/**
 * One DBC signal definition. A message (BO_) is denormalized into every signal
 * row so that a single table can answer both "which messages exist" and
 * "how to decode signal X of message Y".
 */
@Entity
@Table(name = "CV_DBC_RULE")
public class DbcRuleEntity extends BaseEntity {

  @Column(name = "BRAND", nullable = false, length = 64)
  private String brand;

  @Column(name = "IMPORT_UUID", length = 64)
  private String importUuid;

  @Column(name = "MSG_NAME", nullable = false, length = 128)
  private String msgName;

  @Column(name = "TRANSMITTER_NAME", length = 128)
  private String transmitterName;

  @Column(name = "MSG_DLC", nullable = false)
  private Integer msgDlc;

  @Column(name = "CAN_ID", nullable = false)
  private Integer canId;

  @Column(name = "RULE_NAME", nullable = false, length = 128)
  private String ruleName;

  @Column(name = "START_BIT", nullable = false)
  private Integer startBit;

  @Column(name = "BIT_LENGTH", nullable = false)
  private Integer bitLength;

  @Column(name = "BYTE_ORDER", nullable = false, length = 16)
  private String byteOrder;

  @Column(name = "SIGNED", nullable = false)
  private Boolean signed;

  @Column(name = "FACTOR", nullable = false, precision = 20, scale = 9)
  private BigDecimal factor;

  @Column(name = "OFFSET_VALUE", nullable = false, precision = 20, scale = 9)
  private BigDecimal offsetValue;

  @Column(name = "MIN_VALUE", precision = 20, scale = 9)
  private BigDecimal minValue;

  @Column(name = "MAX_VALUE", precision = 20, scale = 9)
  private BigDecimal maxValue;

  @Column(name = "RULE_UNIT", length = 128)
  private String ruleUnit;

  @Column(name = "RECEIVERS", length = 500)
  private String receivers;

  @Column(name = "RULE_FORMULA", nullable = false, length = 512)
  private String ruleFormula;

  @Column(name = "VAL_TXT", columnDefinition = "TEXT")
  private String valTxt;

  public String getBrand() {
    return brand;
  }

  public void setBrand(String brand) {
    this.brand = brand;
  }

  public String getImportUuid() {
    return importUuid;
  }

  public void setImportUuid(String importUuid) {
    this.importUuid = importUuid;
  }

  public String getMsgName() {
    return msgName;
  }

  public void setMsgName(String msgName) {
    this.msgName = msgName;
  }

  public String getTransmitterName() {
    return transmitterName;
  }

  public void setTransmitterName(String transmitterName) {
    this.transmitterName = transmitterName;
  }

  public Integer getMsgDlc() {
    return msgDlc;
  }

  public void setMsgDlc(Integer msgDlc) {
    this.msgDlc = msgDlc;
  }

  public Integer getCanId() {
    return canId;
  }

  public void setCanId(Integer canId) {
    this.canId = canId;
  }

  public String getRuleName() {
    return ruleName;
  }

  public void setRuleName(String ruleName) {
    this.ruleName = ruleName;
  }

  public Integer getStartBit() {
    return startBit;
  }

  public void setStartBit(Integer startBit) {
    this.startBit = startBit;
  }

  public Integer getBitLength() {
    return bitLength;
  }

  public void setBitLength(Integer bitLength) {
    this.bitLength = bitLength;
  }

  public String getByteOrder() {
    return byteOrder;
  }

  public void setByteOrder(String byteOrder) {
    this.byteOrder = byteOrder;
  }

  public Boolean getSigned() {
    return signed;
  }

  public void setSigned(Boolean signed) {
    this.signed = signed;
  }

  public BigDecimal getFactor() {
    return factor;
  }

  public void setFactor(BigDecimal factor) {
    this.factor = factor;
  }

  public BigDecimal getOffsetValue() {
    return offsetValue;
  }

  public void setOffsetValue(BigDecimal offsetValue) {
    this.offsetValue = offsetValue;
  }

  public BigDecimal getMinValue() {
    return minValue;
  }

  public void setMinValue(BigDecimal minValue) {
    this.minValue = minValue;
  }

  public BigDecimal getMaxValue() {
    return maxValue;
  }

  public void setMaxValue(BigDecimal maxValue) {
    this.maxValue = maxValue;
  }

  public String getRuleUnit() {
    return ruleUnit;
  }

  public void setRuleUnit(String ruleUnit) {
    this.ruleUnit = ruleUnit;
  }

  public String getReceivers() {
    return receivers;
  }

  public void setReceivers(String receivers) {
    this.receivers = receivers;
  }

  public String getRuleFormula() {
    return ruleFormula;
  }

  public void setRuleFormula(String ruleFormula) {
    this.ruleFormula = ruleFormula;
  }

  public String getValTxt() {
    return valTxt;
  }

  public void setValTxt(String valTxt) {
    this.valTxt = valTxt;
  }
}
