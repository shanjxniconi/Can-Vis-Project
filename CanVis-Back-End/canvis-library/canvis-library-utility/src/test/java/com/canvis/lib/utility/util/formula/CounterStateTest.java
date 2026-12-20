package com.canvis.lib.utility.util.formula;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigInteger;
import org.junit.jupiter.api.Test;

class CounterStateTest {

  @Test
  void countsUpwardAndDownwardWrapsOfAnUnsignedValue() {
    CounterState state = new CounterState();
    assertEquals(BigInteger.ZERO, state.update(BigInteger.valueOf(65535), 16));
    assertEquals(BigInteger.ONE, state.update(BigInteger.ZERO, 16));
    assertEquals(BigInteger.ONE, state.update(BigInteger.valueOf(10), 16));
    assertEquals(BigInteger.ZERO, state.update(BigInteger.valueOf(65535), 16));
    assertEquals(BigInteger.ONE, state.update(BigInteger.ZERO, 16));

    CounterState downward = new CounterState();
    assertEquals(BigInteger.ZERO, downward.update(BigInteger.ZERO, 16));
    assertEquals(BigInteger.valueOf(-1), downward.update(BigInteger.valueOf(65535), 16));
    assertEquals(BigInteger.ZERO, downward.update(BigInteger.ZERO, 16));
  }

  @Test
  void ignoresOrdinaryIncrementsAndResetsCanUseANewState() {
    CounterState state = new CounterState();
    assertEquals(BigInteger.ZERO, state.update(BigInteger.valueOf(100), 16));
    assertEquals(BigInteger.ZERO, state.update(BigInteger.valueOf(200), 16));
    assertEquals(BigInteger.ZERO, state.jumpCount());
  }

  @Test
  void rejectsInvalidRawValuesAndBitWidths() {
    CounterState state = new CounterState();
    assertThrows(IllegalArgumentException.class, () -> state.update(BigInteger.ONE, 0));
    assertThrows(IllegalArgumentException.class, () -> state.update(BigInteger.ONE, 65));
    assertThrows(IllegalArgumentException.class, () -> state.update(BigInteger.valueOf(-1), 16));
    assertThrows(IllegalArgumentException.class,
        () -> state.update(BigInteger.valueOf(65536), 16));
    assertThrows(IllegalArgumentException.class, () -> state.update(null, 16));
  }
}
