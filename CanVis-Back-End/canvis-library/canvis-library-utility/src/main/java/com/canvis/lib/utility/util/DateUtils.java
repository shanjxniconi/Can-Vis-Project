package com.canvis.lib.utility.util;

import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.DateFormatUtils;

import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.TimeZone;

public final class DateUtils {

  public final static String DEFAULT_DATETIME_PATTERN = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'";

  public final static String EDI_DATETIME_PATTERN = "yyyyMMddHHmm";
  public final static String EDI_DATE_PATTERN = "yyyyMMdd";
  public final static String EDI_TIME_PATTERN = "HHmm";

  public final static String DTO_DATE_PATTERN = "yyyy-MM-dd";

  private final static TimeZone TIME_ZONE_UTC = TimeZone.getTimeZone("UTC");
  private final static int ONE_DAY = 1000 * 60 * 60 * 24;

  public static Builder of() {
    return new Builder();
  }

  public static String format(Date date) {
    return format(date, DEFAULT_DATETIME_PATTERN, TIME_ZONE_UTC, null);
  }

  public static String format(Date date, String defaultText) {
    return format(date, DEFAULT_DATETIME_PATTERN, TIME_ZONE_UTC, defaultText);
  }

  public static String format(Date date, String pattern, TimeZone timeZone, String defaultText) {
    return (date == null) ? defaultText : DateFormatUtils.format(date, pattern, timeZone);
  }

  public static boolean isExpired(Date date) {
    if (date == null) {
      throw new IllegalArgumentException("Date cannot be null");
    }
    return date.getTime() < System.currentTimeMillis();
  }

  public static boolean isWithinDaysFromNow(int days, Date date) {
    if (date == null) {
      throw new IllegalArgumentException("Date cannot be null");
    }
    if (days < 0) {
      throw new IllegalArgumentException("Days cannot be negative");
    }
    long timeDifference = date.getTime() - System.currentTimeMillis();
    long daysDifference = timeDifference / ONE_DAY;
    return daysDifference >= 0 && daysDifference <= days;
  }

  public static Date getDayStartDate(Date date) {
    if (date == null) {
      return null;
    }
    Calendar cal = Calendar.getInstance();
    cal.setTime(date);
    setToStartOfDay(cal);
    return cal.getTime();
  }

  public static Date getDayEndDate(Date date) {
    if (date == null) {
      return null;
    }
    Calendar cal = Calendar.getInstance();
    cal.setTime(date);
    setToEndOfDay(cal);
    return cal.getTime();
  }

  public static boolean isDateBetween(Date from, Date to, Date date) {
    if (from == null || to == null || date == null) {
      return false;
    }
    // check date >= from && date <= to
    return !date.before(from) && !date.after(to);
  }

  // set Calendar 00:00:00
  private static void setToStartOfDay(Calendar cal) {
    cal.set(Calendar.HOUR_OF_DAY, 0);
    cal.set(Calendar.MINUTE, 0);
    cal.set(Calendar.SECOND, 0);
    cal.set(Calendar.MILLISECOND, 0);
  }

  // set Calendar 23:59:59
  private static void setToEndOfDay(Calendar cal) {
    cal.set(Calendar.HOUR_OF_DAY, 23);
    cal.set(Calendar.MINUTE, 59);
    cal.set(Calendar.SECOND, 59);
    cal.set(Calendar.MILLISECOND, 999);
  }

  public static class Builder {

    private Date theDate;
    private String theDateText;

    private String pattern = DEFAULT_DATETIME_PATTERN;
    private String patternTo = DEFAULT_DATETIME_PATTERN;
    private TimeZone timeZone = TIME_ZONE_UTC;
    private String defaultText;

    private Builder(){}

    public String format() {
      return DateUtils.format(theDate, pattern, timeZone, defaultText);
    }

    public String reformat() {

      if(isMaskedDate()) {
        int yyyyStart = StringUtils.indexOf(pattern, "yyyy");
        int mmStart = StringUtils.indexOf(pattern, "MM");
        int ddStart = StringUtils.indexOf(pattern, "dd");
        String yyyy = StringUtils.substring(theDateText, yyyyStart, yyyyStart + 4);
        String mm = StringUtils.substring(theDateText, mmStart, mmStart + 2);
        String dd = StringUtils.substring(theDateText, ddStart, mmStart + 2);
        return StringUtils.replaceEach(patternTo, new String[] {"yyyy", "MM", "dd"}, new String[] {yyyy, mm, dd});
      }

      theDate = parse();
      return DateUtils.format(theDate, patternTo, timeZone, defaultText);
    }

    private boolean isMaskedDate() {
      return StringUtils.contains(theDateText, "?");
    }

    public Date parse() {

      if(StringUtils.isBlank(theDateText) || isMaskedDate()) {
        return null;
      }

      DateFormat df = new SimpleDateFormat(pattern);
      df.setLenient(false);
      df.setTimeZone(timeZone);
      try {
        return df.parse(theDateText);
      } catch (ParseException e) {
        throw new IllegalArgumentException(String.format("Failed to parse dateText to date, [%s] -> [%s]", theDateText, pattern), e);
      }
    }

    public Date parseWithLenient() {

      if(StringUtils.isBlank(theDateText) || isMaskedDate()) {
        return null;
      }

      DateFormat df = new SimpleDateFormat(pattern);
      df.setLenient(true);
      df.setTimeZone(timeZone);
      try {
        return df.parse(theDateText);
      } catch (ParseException e) {
        throw new IllegalArgumentException(String.format("Failed to parse dateText to date, [%s] -> [%s]", theDateText, pattern), e);
      }
    }

    public Date parse4Edi() {
      pattern = EDI_DATETIME_PATTERN;
      return parse();
    }

    public Builder theDate(Date theDate) {
      this.theDate = theDate;
      return this;
    }

    public Builder theDateText(String theDateText) {
      this.theDateText = theDateText;
      return this;
    }

    public Builder pattern(String pattern) {
      this.pattern = pattern;
      return this;
    }

    public Builder patternTo(String pattern) {
      this.patternTo = pattern;
      return this;
    }

    public Builder timeZone(TimeZone timeZone) {
      this.timeZone = timeZone;
      return this;
    }

    public Builder defaultText(String defaultText) {
      this.defaultText = defaultText;
      return this;
    }
  }

}
