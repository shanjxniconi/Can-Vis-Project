package com.canvis.lib.utility.exception;

public class ForbiddenError extends Error {

  private final String[] privileges;

  public ForbiddenError(String message) {
    this(message, new String[0]);
  }

  public ForbiddenError(String message, String[] privileges) {
    super(message);
    this.privileges = privileges == null ? new String[0] : privileges;
  }

  public String[] missingPrivileges() {
    return privileges;
  }
}
