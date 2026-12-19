package com.canvis.lib.utility.dto.dbc;

/** One entry of a DBC VAL_ line: raw value -> human readable label. */
public record DbcValue(long value, String text) {
}
