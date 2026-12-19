package com.canvis.lib.spring.exception;

import com.canvis.lib.utility.dto.ErrorResponseDto;
import com.canvis.lib.utility.exception.BadRequestError;
import com.canvis.lib.utility.exception.DataNotFoundError;
import com.canvis.lib.utility.exception.HttpIOError;
import com.canvis.lib.utility.exception.IOError;
import com.canvis.lib.utility.exception.InvalidClientRequestException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Shared REST error renderer. Concrete services extend it and add
 * {@code @RestControllerAdvice} so the handler is picked up by their own
 * component scan.
 */
public abstract class DefaultGlobalExceptionHandler {

  private static final Logger logger = LoggerFactory.getLogger(DefaultGlobalExceptionHandler.class);

  @ExceptionHandler(DataNotFoundError.class)
  public final ResponseEntity<ErrorResponseDto> handle(DataNotFoundError ex) {
    logger.warn("Not found: {}", ex.getMessage());
    return response(HttpStatus.NOT_FOUND, "entity-not-found", ex.getMessage());
  }

  @ExceptionHandler({BadRequestError.class, InvalidClientRequestException.class})
  public final ResponseEntity<ErrorResponseDto> handleBadRequest(RuntimeException ex) {
    logger.warn("Bad request: {}", ex.getMessage());
    return response(HttpStatus.BAD_REQUEST, "invalid-request", ex.getMessage());
  }

  @ExceptionHandler(HttpIOError.class)
  public final ResponseEntity<ErrorResponseDto> handle(HttpIOError ex) {
    logger.error("Downstream service failure.", ex);
    return response(HttpStatus.SERVICE_UNAVAILABLE, "other-service-unavailable", ex.getMessage());
  }

  @ExceptionHandler(IOError.class)
  public final ResponseEntity<ErrorResponseDto> handle(IOError ex) {
    logger.error("IO failure.", ex);
    return response(HttpStatus.BAD_GATEWAY, "io-error", ex.getMessage());
  }

  @ExceptionHandler(RuntimeException.class)
  public ResponseEntity<ErrorResponseDto> handleRuntime(RuntimeException ex) {
    logger.error("Unhandled request failure.", ex);
    return response(HttpStatus.INTERNAL_SERVER_ERROR, "unknown-exception", ex.getMessage());
  }

  private ResponseEntity<ErrorResponseDto> response(HttpStatus status, String code, String message) {
    return new ResponseEntity<>(new ErrorResponseDto(code, requestId(), message), new HttpHeaders(), status);
  }

  protected String requestId() {
    if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
      return attrs.getRequest().getHeader("x-request-id");
    }
    return null;
  }
}
