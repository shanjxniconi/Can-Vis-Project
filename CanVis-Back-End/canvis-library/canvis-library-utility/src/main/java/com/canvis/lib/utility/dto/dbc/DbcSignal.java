package com.canvis.lib.utility.dto.dbc;

import java.math.BigDecimal;
import java.util.List;

/** A parsed SG_ line, keeping both the raw formula and its structured form. */
public record DbcSignal(
    String name,
    int startBit,
    int bitLength,
    String byteOrder,
    boolean signed,
    BigDecimal factor,
    BigDecimal offset,
    BigDecimal min,
    BigDecimal max,
    String unit,
    String receivers,
    String formula,
    List<DbcValue> values) {
}
