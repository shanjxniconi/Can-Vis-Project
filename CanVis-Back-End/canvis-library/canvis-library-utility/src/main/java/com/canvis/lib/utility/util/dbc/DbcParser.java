package com.canvis.lib.utility.util.dbc;

import com.canvis.lib.utility.dto.dbc.DbcMessage;
import com.canvis.lib.utility.dto.dbc.DbcSignal;
import com.canvis.lib.utility.dto.dbc.DbcValue;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Minimal but strict DBC reader: BO_ / SG_ define messages and signals, VAL_
 * supplies their value labels, every other section is ignored.
 */
public class DbcParser {

  private static final Pattern MESSAGE = Pattern.compile(
      "^BO_\\s+(\\d+)\\s+([A-Za-z0-9_]+)\\s*:\\s*(\\d+)\\s+(\\S+)\\s*$");

  private static final Pattern SIGNAL = Pattern.compile(
      "^SG_\\s+([A-Za-z0-9_]+)\\s*(?:[Mm]\\d*[Mm]?\\s+)?:\\s*(\\d+)\\s*\\|\\s*(\\d+)\\s*@\\s*([01])\\s*([+-])"
          + "\\s*\\(\\s*([^,]+?)\\s*,\\s*([^)]+?)\\s*\\)"
          + "\\s*\\[\\s*([^|\\]]*?)\\s*\\|\\s*([^\\]]*?)\\s*\\]"
          + "\\s*\"([^\"]*)\"\\s*(.*)$");

  private static final Pattern VALUE_LINE = Pattern.compile(
      "^VAL_\\s+(\\d+)\\s+([A-Za-z0-9_]+)\\s+(.*)$");

  private static final Pattern VALUE_PAIR = Pattern.compile(
      "([+-]?\\d+)\\s+\"((?:\\\\.|[^\"\\\\])*)\"");

  private static final int MAX_CAN_ID = 0x1FFFFFFF;
  private static final int MAX_DLC = 64;
  private static final int MAX_START_BIT = 511;
  private static final int MAX_BIT_LENGTH = 64;

  public List<DbcMessage> parse(String text) {
    if (text == null || text.trim().isEmpty()) {
      throw new IllegalArgumentException("DBC content is empty");
    }
    String[] lines = text.split("\r\n|\r|\n", -1);
    Map<String, List<DbcValue>> valuesBySignal = parseValueTables(lines);

    List<DbcMessage> messages = new ArrayList<>();
    List<DbcSignal> signals = null;
    String msgName = null;
    int canId = 0;
    int dlc = 0;
    String transmitter = null;

    for (int i = 0; i < lines.length; i++) {
      String line = lines[i].trim();
      if (line.isEmpty()) {
        continue;
      }
      if (line.startsWith("BO_ ")) {
        if (msgName != null) {
          messages.add(new DbcMessage(msgName, canId, dlc, transmitter, List.copyOf(signals)));
        }
        Matcher m = MESSAGE.matcher(line);
        if (!m.matches()) {
          throw new IllegalArgumentException("Malformed BO_ line " + (i + 1) + ": " + line);
        }
        long rawId = Long.parseLong(m.group(1));
        canId = (int) (rawId & MAX_CAN_ID);
        msgName = m.group(2);
        dlc = Integer.parseInt(m.group(3));
        transmitter = m.group(4);
        if (dlc < 0 || dlc > MAX_DLC) {
          throw new IllegalArgumentException("Invalid DLC " + dlc + " on line " + (i + 1));
        }
        signals = new ArrayList<>();
      } else if (line.startsWith("SG_ ")) {
        if (msgName == null) {
          throw new IllegalArgumentException("SG_ line before any BO_ line at line " + (i + 1));
        }
        Matcher m = SIGNAL.matcher(line);
        if (!m.matches()) {
          throw new IllegalArgumentException("Malformed SG_ line " + (i + 1) + ": " + line);
        }
        int startBit = Integer.parseInt(m.group(2));
        int bitLength = Integer.parseInt(m.group(3));
        if (startBit < 0 || startBit > MAX_START_BIT) {
          throw new IllegalArgumentException("Invalid start bit " + startBit + " on line " + (i + 1));
        }
        if (bitLength < 1 || bitLength > MAX_BIT_LENGTH) {
          throw new IllegalArgumentException("Invalid bit length " + bitLength + " on line " + (i + 1));
        }
        String byteOrder = "0".equals(m.group(4)) ? "MOTOROLA" : "INTEL";
        boolean signed = "-".equals(m.group(5));
        BigDecimal factor = decimal(m.group(6), "factor", i + 1);
        BigDecimal offset = decimal(m.group(7), "offset", i + 1);
        BigDecimal min = optionalDecimal(m.group(8), "minimum", i + 1);
        BigDecimal max = optionalDecimal(m.group(9), "maximum", i + 1);
        String unit = m.group(10).trim();
        String receivers = m.group(11).trim().replaceAll("\\s+", ",");
        List<DbcValue> values = valuesBySignal.getOrDefault(
            valueKey(canId, m.group(1)), List.of());
        signals.add(new DbcSignal(m.group(1), startBit, bitLength, byteOrder, signed,
            factor, offset, min, max, unit, receivers, line.substring(line.indexOf(':') + 1).trim(),
            values));
      }
    }

    if (msgName != null) {
      messages.add(new DbcMessage(msgName, canId, dlc, transmitter, List.copyOf(signals)));
    }
    if (messages.isEmpty()) {
      throw new IllegalArgumentException("No BO_ message found in DBC content");
    }
    return messages;
  }

  /** VAL_ lines may appear anywhere after the signal definitions; collect them first. */
  private static Map<String, List<DbcValue>> parseValueTables(String[] lines) {
    Map<String, List<DbcValue>> valuesBySignal = new HashMap<>();
    for (int i = 0; i < lines.length; i++) {
      String line = lines[i].trim();
      if (!line.startsWith("VAL_ ")) {
        continue;
      }
      Matcher m = VALUE_LINE.matcher(line);
      if (!m.matches()) {
        throw new IllegalArgumentException("Malformed VAL_ line " + (i + 1) + ": " + line);
      }
      int canId = (int) (Long.parseLong(m.group(1)) & MAX_CAN_ID);
      String signalName = m.group(2);
      Matcher pair = VALUE_PAIR.matcher(m.group(3));
      List<DbcValue> values = new ArrayList<>();
      while (pair.find()) {
        long value;
        try {
          value = Long.parseLong(pair.group(1));
        } catch (NumberFormatException e) {
          throw new IllegalArgumentException(
              "Invalid VAL_ value '" + pair.group(1) + "' on line " + (i + 1));
        }
        values.add(new DbcValue(value, unescape(pair.group(2))));
      }
      if (values.isEmpty()) {
        throw new IllegalArgumentException("Malformed VAL_ line " + (i + 1) + ": " + line);
      }
      valuesBySignal.put(valueKey(canId, signalName), List.copyOf(values));
    }
    return valuesBySignal;
  }

  private static String valueKey(int canId, String signalName) {
    return canId + "\u0000" + signalName;
  }

  private static String unescape(String text) {
    StringBuilder sb = new StringBuilder(text.length());
    for (int i = 0; i < text.length(); i++) {
      char c = text.charAt(i);
      if (c == '\\' && i + 1 < text.length()) {
        char next = text.charAt(++i);
        switch (next) {
          case 'n':
            sb.append('\n');
            break;
          case 'r':
            sb.append('\r');
            break;
          case 't':
            sb.append('\t');
            break;
          default:
            sb.append(next);
        }
      } else {
        sb.append(c);
      }
    }
    return sb.toString();
  }

  private static BigDecimal decimal(String value, String field, int line) {
    try {
      return new BigDecimal(value.trim());
    } catch (NumberFormatException e) {
      throw new IllegalArgumentException("Invalid " + field + " '" + value + "' on line " + line);
    }
  }

  private static BigDecimal optionalDecimal(String value, String field, int line) {
    String text = value == null ? "" : value.trim();
    return text.isEmpty() ? null : decimal(text, field, line);
  }
}
