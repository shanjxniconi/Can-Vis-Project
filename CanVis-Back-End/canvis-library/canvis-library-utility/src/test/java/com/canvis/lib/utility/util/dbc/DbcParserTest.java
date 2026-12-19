package com.canvis.lib.utility.util.dbc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.canvis.lib.utility.dto.dbc.DbcMessage;
import com.canvis.lib.utility.dto.dbc.DbcSignal;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class DbcParserTest {

  private final DbcParser parser = new DbcParser();

  @Test
  void parsesMessagesAndSignals() {
    String dbc = "VERSION \"\"\n"
        + "BO_ 2566844926 HS_ABS: 8 HS_ABS\n"
        + " SG_ AbsActive : 0|1@0+ (1,0) [0|1] \"\" Vector__XXX\n"
        + " SG_ WheelSpeed : 8|16@1- (0.01,0) [0|655.35] \"km/h\" FL,FR\n"
        + "BO_ 291 VCU_Status: 8 VCU\n"
        + " SG_ Torque : 16|12@1+ (0.5,-100) [-100|100] \"Nm\" Vector__XXX\n";

    List<DbcMessage> messages = parser.parse(dbc);

    assertEquals(2, messages.size());
    DbcMessage abs = messages.get(0);
    assertEquals("HS_ABS", abs.name());
    assertEquals(0x1FFFFFFF & 2566844926L, abs.canId());
    assertEquals(8, abs.dlc());
    assertEquals("HS_ABS", abs.transmitter());
    assertEquals(2, abs.signals().size());

    DbcSignal active = abs.signals().get(0);
    assertEquals("AbsActive", active.name());
    assertEquals("MOTOROLA", active.byteOrder());
    assertFalse(active.signed());
    assertEquals(0, active.startBit());
    assertEquals(1, active.bitLength());

    DbcSignal speed = abs.signals().get(1);
    assertEquals("INTEL", speed.byteOrder());
    assertTrue(speed.signed());
    assertEquals(0.01, speed.factor().doubleValue());
    assertEquals("km/h", speed.unit());
    assertEquals("FL,FR", speed.receivers());

    DbcSignal torque = messages.get(1).signals().get(0);
    assertEquals(new BigDecimal("0.5"), torque.factor());
    assertEquals(new BigDecimal("-100"), torque.offset());
    assertEquals("Nm", torque.unit());
  }

  @Test
  void rejectsSignalBeforeMessage() {
    assertThrows(IllegalArgumentException.class,
        () -> parser.parse(" SG_ Orphan : 0|8@1+ (1,0) [0|0] \"\" X\n"));
  }

  @Test
  void rejectsMalformedSignal() {
    assertThrows(IllegalArgumentException.class,
        () -> parser.parse("BO_ 1 M: 8 T\n SG_ Bad 0|8\n"));
  }

  @Test
  void rejectsEmptyContent() {
    assertThrows(IllegalArgumentException.class, () -> parser.parse("   "));
  }
}
