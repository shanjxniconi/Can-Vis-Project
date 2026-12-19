package com.canvis.lib.utility.exception;

public class IOError extends Error {
  
  public IOError(String message, Exception e) {
    super(message, e);
  }
  
  public IOError(String message) {
    super(message);
  }
}
