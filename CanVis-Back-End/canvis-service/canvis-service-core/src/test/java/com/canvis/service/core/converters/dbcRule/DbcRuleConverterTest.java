package com.canvis.service.core.converters.dbcRule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.canvis.service.core.dto.dbcRule.DbcRuleDto;
import com.canvis.service.core.dto.dbcRule.DbcRuleRequest;
import com.canvis.service.core.entity.dbcRule.DbcRuleEntity;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class DbcRuleConverterTest {

  @Test
  void mapsRequestToEntityAndBackToDto() {
    DbcRuleRequest request = DbcRuleRequest.of()
        .brand("BYD")
        .msgName("MsgA")
        .transmitterName("ECU_A")
        .msgDlc(8)
        .canId(100)
        .ruleName("SigA")
        .startBit(8)
        .bitLength(16)
        .byteOrder("MOTOROLA")
        .signed(true)
        .factor(new BigDecimal("0.5"))
        .offsetValue(new BigDecimal("-1"))
        .ruleFormula("0.5x-1")
        .build();
    DbcRuleEntity rule = new DbcRuleEntity();
    rule.setCommonProperties();
    DbcRuleConverter.apply(rule, request);

    DbcRuleDto dto = DbcRuleConverter.toDto(rule);
    assertEquals("BYD", dto.brand());
    assertEquals("SigA", dto.ruleName());
    assertEquals("MOTOROLA", dto.byteOrder());
    assertEquals(0, new BigDecimal("0.5").compareTo(dto.factor()));
    assertTrue(dto.signed());
  }

  @Test
  void mapsValJsonToValTxtAndBack() {
    String valJson = "[{\"value\":0,\"text\":\"Off\"}]";
    DbcRuleRequest request = DbcRuleRequest.of()
        .msgName("MsgA")
        .ruleName("SigA")
        .byteOrder("MOTOROLA")
        .ruleFormula("1")
        .valJson(valJson)
        .build();
    DbcRuleEntity rule = new DbcRuleEntity();
    rule.setCommonProperties();
    DbcRuleConverter.apply(rule, request);
    assertEquals(valJson, rule.getValTxt());
    assertEquals(valJson, DbcRuleConverter.toDto(rule).valJson());
  }

  @Test
  void stripsStorageScaleFromDecimalColumns() {
    DbcRuleEntity rule = new DbcRuleEntity();
    rule.setCommonProperties();
    rule.setBrand("Geely");
    rule.setMsgName("HS_ABS");
    rule.setRuleName("DSC_Status");
    rule.setByteOrder("MOTOROLA");
    rule.setFactor(new BigDecimal("1.000000000000000"));
    rule.setOffsetValue(new BigDecimal("0E-15"));
    rule.setMinValue(new BigDecimal("0.000000000000000"));
    rule.setMaxValue(new BigDecimal("1.000000000000000"));

    DbcRuleDto dto = DbcRuleConverter.toDto(rule);
    assertEquals("1", dto.factor().toString());
    assertEquals("0", dto.offsetValue().toString());
    assertEquals("0", dto.minValue().toString());
    assertEquals("1", dto.maxValue().toString());
  }
}
