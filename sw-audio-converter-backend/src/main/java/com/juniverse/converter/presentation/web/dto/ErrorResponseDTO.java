package com.juniverse.converter.presentation.web.dto;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

/**
 * @author ajuarez
 */
public record ErrorResponseDTO(String errorCode, String message, LocalDateTime timestamp) {
  /**
   * Creates an error response stamped with the current UTC time.
   *
   * @param errorCode the error code name
   * @param message the error message
   * @return the error response
   */
  public static ErrorResponseDTO of(String errorCode, String message) {
    return new ErrorResponseDTO(errorCode, message, LocalDateTime.now(ZoneOffset.UTC));
  }
}
