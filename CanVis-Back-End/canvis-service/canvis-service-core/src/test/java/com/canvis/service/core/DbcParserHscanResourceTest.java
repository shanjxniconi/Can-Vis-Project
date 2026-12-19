package com.canvis.service.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.canvis.lib.utility.dto.dbc.DbcMessage;
import com.canvis.lib.utility.dto.dbc.DbcSignal;
import com.canvis.lib.utility.util.dbc.DbcParser;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

class DbcParserHscanResourceTest {

  @Test
  void parsesBundledHscanDbc() throws Exception {
    String text;
    try (InputStream in = getClass().getResourceAsStream("/hscan_dbc.txt")) {
      assertNotNull(in);
      text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
    }

    List<DbcMessage> messages = new DbcParser().parse(text);

    assertEquals(148, messages.size());
    DbcMessage central = messages.stream()
        .filter(m -> "HS_IC_CentralConfig".equals(m.name()))
        .findFirst()
        .orElseThrow();
    assertEquals(42, central.signals().size());
    List<DbcSignal> vinSignals = central.signals().stream()
        .filter(s -> s.name().startsWith("C10") && s.name().contains("VIN"))
        .toList();
    assertEquals(3, vinSignals.size());
    assertTrue(vinSignals.stream().allMatch(s -> "MOTOROLA".equals(s.byteOrder())));
    assertFalse(vinSignals.stream().anyMatch(DbcSignal::signed));
    DbcSignal index = central.signals().stream()
        .filter(s -> "Central_Config_Index".equals(s.name()))
        .findFirst()
        .orElseThrow();
    assertEquals(41, index.values().size());
    assertEquals(49152L, index.values().get(0).value());
    assertEquals("C000", index.values().get(0).text());
  }
}
