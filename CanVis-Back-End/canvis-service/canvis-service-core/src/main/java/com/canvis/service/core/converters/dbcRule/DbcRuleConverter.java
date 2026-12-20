package com.canvis.service.core.converters.dbcRule;

import java.math.BigDecimal;
import com.canvis.service.core.dto.dbcRule.DbcRuleDto;
import com.canvis.service.core.dto.dbcRule.DbcRuleRequest;
import com.canvis.service.core.entity.dbcRule.DbcRuleEntity;

/** Entity <-> DTO mapping for CV_DBC_RULE. */
public final class DbcRuleConverter {

  private DbcRuleConverter() {
  }

  /**
   * DECIMAL(20,9) columns always come back with scale 9 (1.000000000, 0E-9).
   * Strip that storage scale before the value leaves the service so the JSON
   * stays 1 / 0 instead of exposing the column definition.
   */
  static BigDecimal plain(BigDecimal value) {
    if (value == null) {
      return null;
    }
    if (value.compareTo(BigDecimal.ZERO) == 0) {
      return BigDecimal.ZERO;
    }
    BigDecimal stripped = value.stripTrailingZeros();
    return stripped.scale() < 0 ? stripped.setScale(0) : stripped;
  }

  public static DbcRuleDto toDto(DbcRuleEntity rule) {
    if (rule == null) {
      return null;
    }
    return DbcRuleDto.of()
        .id(rule.getId())
        .uuid(rule.getUuid())
        .brand(rule.getBrand())
        .importUuid(rule.getImportUuid())
        .msgName(rule.getMsgName())
        .transmitterName(rule.getTransmitterName())
        .msgDlc(rule.getMsgDlc())
        .canId(rule.getCanId())
        .ruleName(rule.getRuleName())
        .startBit(rule.getStartBit())
        .bitLength(rule.getBitLength())
        .byteOrder(rule.getByteOrder())
        .signed(rule.getSigned())
        .factor(plain(rule.getFactor()))
        .offsetValue(plain(rule.getOffsetValue()))
        .minValue(plain(rule.getMinValue()))
        .maxValue(plain(rule.getMaxValue()))
        .ruleUnit(rule.getRuleUnit())
        .receivers(rule.getReceivers())
        .ruleFormula(rule.getRuleFormula())
        .valJson(rule.getValTxt())
        .created(rule.getCreated())
        .updated(rule.getUpdated())
        .build();
  }

  public static void apply(DbcRuleEntity rule, DbcRuleRequest request) {
    rule.setBrand(request.brand());
    rule.setMsgName(request.msgName());
    rule.setTransmitterName(request.transmitterName());
    rule.setMsgDlc(request.msgDlc());
    rule.setCanId(request.canId());
    rule.setRuleName(request.ruleName());
    rule.setStartBit(request.startBit());
    rule.setBitLength(request.bitLength());
    rule.setByteOrder(request.byteOrder());
    rule.setSigned(request.signed());
    rule.setFactor(plain(request.factor()));
    rule.setOffsetValue(plain(request.offsetValue()));
    rule.setMinValue(plain(request.minValue()));
    rule.setMaxValue(plain(request.maxValue()));
    rule.setRuleUnit(request.ruleUnit());
    rule.setReceivers(request.receivers());
    rule.setRuleFormula(request.ruleFormula());
    rule.setValTxt(request.valJson());
  }
}
