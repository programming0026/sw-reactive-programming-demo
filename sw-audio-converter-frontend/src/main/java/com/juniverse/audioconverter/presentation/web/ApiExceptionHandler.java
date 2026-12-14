package com.juniverse.audioconverter.presentation.web;

import com.juniverse.audioconverter.domain.exception.ConversionException;
import com.juniverse.audioconverter.domain.exception.ErrorCodes;
import com.juniverse.audioconverter.presentation.web.dto.ErrorResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

/**
 * Turns the errors raised before the stream starts into JSON responses with a proper status.
 *
 * @author ajuarez
 */
@RestControllerAdvice
@Slf4j
public class ApiExceptionHandler {
  /**
   * Handles a failed conversion or download.
   *
   * @param error the failure
   * @return the error description with the matching status
   */
  @ExceptionHandler(ConversionException.class)
  public ResponseEntity<ErrorResponse> handleConversion(ConversionException error) {
    return ResponseEntity.status(statusOf(error.getErrorCode()))
        .body(new ErrorResponse(error.getErrorCode(), error.getMessage()));
  }

  /**
   * Handles malformed requests, such as a missing file or format.
   *
   * @param error the framework exception that carries the status
   * @return the error description with the same status
   */
  @ExceptionHandler(ResponseStatusException.class)
  public ResponseEntity<ErrorResponse> handleStatus(ResponseStatusException error) {
    return ResponseEntity.status(error.getStatusCode())
        .body(new ErrorResponse(ErrorCodes.BAD_REQUEST, "The request is not valid"));
  }

  /**
   * Handles anything else without leaking internal details.
   *
   * @param error the unexpected failure
   * @return a generic description
   */
  @ExceptionHandler(Exception.class)
  public ResponseEntity<ErrorResponse> handleUnexpected(Exception error) {
    log.error("Unexpected error", error);
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
        .body(new ErrorResponse(ErrorCodes.INTERNAL_ERROR, "Internal server error"));
  }

  /**
   * Chooses the HTTP status that matches an error code: 400 for an invalid or unchanged format, 502
   * when the conversion service cannot be reached, 422 when it fails to convert the file, and 500
   * for any other code.
   *
   * @param errorCode the code of the failure
   * @return the status to answer with
   */
  private HttpStatus statusOf(String errorCode) {
    return switch (errorCode) {
      case ErrorCodes.INVALID_FORMAT, ErrorCodes.SAME_FORMAT -> HttpStatus.BAD_REQUEST;
      case ErrorCodes.BACKEND_UNAVAILABLE -> HttpStatus.BAD_GATEWAY;
      case ErrorCodes.CONVERSION_FAILED -> HttpStatus.UNPROCESSABLE_CONTENT;
      default -> HttpStatus.INTERNAL_SERVER_ERROR;
    };
  }
}
