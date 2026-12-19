package com.canvis.service.core.exception;

import com.canvis.lib.spring.exception.DefaultGlobalExceptionHandler;
import com.canvis.lib.utility.dto.ErrorResponseDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

@RestControllerAdvice
public class RestExceptionHandler extends DefaultGlobalExceptionHandler {

  private static final Logger logger = LoggerFactory.getLogger(RestExceptionHandler.class);

  @ExceptionHandler(MaxUploadSizeExceededException.class)
  public ResponseEntity<ErrorResponseDto> handleUploadTooLarge(MaxUploadSizeExceededException ex) {
    logger.warn("Rejected oversized upload: {}", ex.getMessage());
    return new ResponseEntity<>(
        new ErrorResponseDto("upload-too-large", requestId(), "DBC file exceeds the 20MB upload limit"),
        new HttpHeaders(), HttpStatus.BAD_REQUEST);
  }

  @ExceptionHandler({MissingServletRequestParameterException.class, MissingServletRequestPartException.class})
  public ResponseEntity<ErrorResponseDto> handleMissingParameter(Exception ex) {
    logger.warn("Missing request parameter: {}", ex.getMessage());
    return new ResponseEntity<>(new ErrorResponseDto("invalid-request", requestId(), ex.getMessage()),
        new HttpHeaders(), HttpStatus.BAD_REQUEST);
  }

  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  public ResponseEntity<ErrorResponseDto> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
    logger.warn("Invalid parameter type: {}", ex.getMessage());
    return new ResponseEntity<>(
        new ErrorResponseDto("invalid-request", requestId(), "Invalid value for " + ex.getName()),
        new HttpHeaders(), HttpStatus.BAD_REQUEST);
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<ErrorResponseDto> handleUnreadableBody(HttpMessageNotReadableException ex) {
    logger.warn("Unreadable request body: {}", ex.getMessage());
    return new ResponseEntity<>(
        new ErrorResponseDto("invalid-request", requestId(), "Malformed request body"),
        new HttpHeaders(), HttpStatus.BAD_REQUEST);
  }

  @ExceptionHandler(IllegalArgumentException.class)
  public ResponseEntity<ErrorResponseDto> handleIllegalArgument(IllegalArgumentException ex) {
    logger.warn("Invalid request: {}", ex.getMessage());
    return new ResponseEntity<>(new ErrorResponseDto("invalid-request", requestId(), ex.getMessage()),
        new HttpHeaders(), HttpStatus.BAD_REQUEST);
  }
}
