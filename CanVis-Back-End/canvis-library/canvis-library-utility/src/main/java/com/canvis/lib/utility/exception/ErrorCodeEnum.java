package com.canvis.lib.utility.exception;

public enum ErrorCodeEnum {

  MISSING_CLIENT_ID("client-missing-client-id", "Missing Client ID"),
  MISSING_EMAIL("client-missing-email", "Missing Email"),
  MISSING_NAME("client-missing-name", "Missing Name"),
  MISSING_BIZ_ID("client-missing-biz", "Missing Biz Id"),
  MISSING_TIMESTAMP("client-missing-timestamp", "Missing Timestamp"),
  MISSING_PASSWORD("client-missing-password", "Missing Password"),
  MISSING_PUBKEY("client-missing-pubkey", "Missing Public Key"),
  MISSING_W3_ADDRESS("client-missing-w3address", "Missing w3 Address"),
  MISSING_CREDENTIAL("client-missing-credential", "Missing credential (password, public-key, w3address)"),
  MISSING_USER_DATA("client-missing-user-data", "Missing User Data"),
  MISSING_COUNTRY("client-missing-country", "Missing User Country"),
  MISSING_USER_TYPE("client-missing-user-type", "Missing User Type"),
  MISSING_ADDRESS("client-missing-address", "Missing Address Data"),
  MISSING_PHONE_NUMBER("client-missing-phone", "Missing Phone Number"),
  MISSING_OTP_CODE("client-missing-otp", "Missing OTP Code"),
  MISSING_CHALLENGE_CODE("client-missing-challenge-code", "Missing Challenge Code"),
  MISSING_PROFILE_ID("client-missing-profile-id", "Missing Profile ID"),
  MISSING_FLOW("client-missing-flow", "Missing Flow"),
  MISSING_CONTENT("client-missing-content", "Missing Content"),

  INVALID_GSID_OR_SUBJECT("client-invalid-gsid-subject", "Invalid GSID or Subject"),
  INVALID_SUBJECT_ON_TOKEN("client-invalid-subject", "Invalid Subject on Token"),
  INVALID_EMAIL("client-invalid-email", "Invalid Email"),
  INVALID_COUNTRY("client-invalid-country-code", "Invalid Country Code"),
  INVALID_USER_TYPE("client-invalid-user-type", "Invalid User Type"),
  INVALID_OTP_CODE("client-invalid-otp", "Invalid OTP Code"),
  INVALID_CHALLENGE_CODE("client-challenge-code", "Invalid Challenge Code"),
  INVALID_WORKFLOW_STEP("client-invalid-workflow-step", "Invalid Workflow Step"),
  INVALID_COMMAND("client-invalid-command", "Invalid Command"),
  INVALID_INPUT_DATA("client-invalid-input-data", "Invalid Input Data"),

  AUTH_CODE_TIMEOUT("auth-code-timeout", "Auth Code Timeout"),
  EMAIL_ALREADY_REGISTERED("email-already-registered", "This 'Email' has already been used, please try login."),
  PHONE_ALREADY_REGISTERED("phone-already-registered", "This 'Phone' has already been used, please try login."),
  KEY_ALREADY_REGISTERED("key-already-registered", "This 'Key' has already been used, please try login."),
  W3_ADDRESS_ALREADY_REGISTERED("w3address-already-registered", "This 'web3 address' has already been used, please try login."),

  SYSTEM_ERROR("sys-error", "System Error"), // default

  ;

  ErrorCodeEnum(String code, String message) {
    this.code = code;
    this.message = message;
  }

  public String code() {
    return code;
  }

  public String message() {
    return message;
  }

  private final String code;
  private final String message;
}
