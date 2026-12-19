package com.canvis.lib.utility.dto.dbc;

import java.util.List;

/** A parsed BO_ block: one message plus the signals that follow it. */
public record DbcMessage(
    String name,
    int canId,
    int dlc,
    String transmitter,
    List<DbcSignal> signals) {
}
