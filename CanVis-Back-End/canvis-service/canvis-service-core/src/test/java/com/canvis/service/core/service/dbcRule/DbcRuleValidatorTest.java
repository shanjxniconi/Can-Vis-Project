package com.canvis.service.core.service.dbcRule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.canvis.service.core.dto.dbcRule.DbcRuleRequest;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class DbcRuleValidatorTest {

  private DbcRuleRequest.Builder valid() {
    return DbcRuleRequest.of()
        .brand(" BYD ")
        .msgName("MsgA")
        .msgDlc(8)
        .canId(100)
        .ruleName("SigA")
        .startBit(0)
        .bitLength(8)
        .byteOrder("intel")
        .signed(false)
        .factor(new BigDecimal("0.5"));
  }

  @Test
  void trimsBrandAndAcceptsValidRule() {
    DbcRuleRequest request = valid().build();
    DbcRuleValidator.validate(request);
    assertEquals("BYD", DbcRuleValidator.requireBrand(request.brand()));
  }

  @Test
  void rejectsBlankBrand() {
    DbcRuleRequest request = valid().brand(" ").build();
    assertThrows(IllegalArgumentException.class, () -> DbcRuleValidator.requireBrand(request.brand()));
  }

  @Test
  void rejectsUnknownByteOrder() {
    DbcRuleRequest request = valid().byteOrder("BIG").build();
    assertThrows(IllegalArgumentException.class, () -> DbcRuleValidator.validate(request));
  }

  @Test
  void rejectsOutOfRangeCanIdAndBitLength() {
    assertThrows(IllegalArgumentException.class,
        () -> DbcRuleValidator.validate(valid().canId(0x20000000).build()));
    assertThrows(IllegalArgumentException.class,
        () -> DbcRuleValidator.validate(valid().bitLength(65).build()));
  }

  @Test
  void acceptsLongDescriptionUnitAndRejectsOverlongUnit() {
    DbcRuleValidator.validate(valid().ruleUnit("x".repeat(128)).build());
    assertThrows(IllegalArgumentException.class,
        () -> DbcRuleValidator.validate(valid().ruleUnit("x".repeat(129)).build()));
  }

  @Test
  void validatesValJson() {
    DbcRuleValidator.validate(valid().valJson("[{\"value\":0,\"text\":\"Off\"}]").build());
    assertThrows(IllegalArgumentException.class,
        () -> DbcRuleValidator.validate(valid().valJson("not-json").build()));
    assertThrows(IllegalArgumentException.class,
        () -> DbcRuleValidator.validate(valid().valJson("{\"value\":0}").build()));
  }

  @Test
  void defaultsOptionalNumbers() {
    assertEquals(BigDecimal.ONE, DbcRuleValidator.factorOrOne(null));
    assertEquals(BigDecimal.ZERO, DbcRuleValidator.offsetOrZero(null));
  }
}
