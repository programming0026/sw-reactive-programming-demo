package com.juniverse.converter.presentation.web;

import com.juniverse.converter.domain.exception.AudioConversionException;
import com.juniverse.converter.presentation.web.dto.ErrorResponseDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * @author ajuarez
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

  /**
   * Maps an {@link AudioConversionException} to an HTTP status: 400 for INVALID_FORMAT, 422 for
   * CONVERSION_FAILED and 500 for FILE_PROCESSING_ERROR.
   *
   * @param ex the conversion exception
   * @return the error response with the matching status
   */
  @ExceptionHandler(AudioConversionException.class)
  public ResponseEntity<ErrorResponseDTO> handleAudioConversionException(
      AudioConversionException ex) {
    log.error("AudioConversionException [{}]: {}", ex.getErrorCode(), ex.getMessage());
    HttpStatus status =
        switch (ex.getErrorCode()) {
          case INVALID_FORMAT -> HttpStatus.BAD_REQUEST;
          case CONVERSION_FAILED -> HttpStatus.UNPROCESSABLE_CONTENT;
          case FILE_PROCESSING_ERROR -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
    return ResponseEntity.status(status)
        .body(ErrorResponseDTO.of(ex.getErrorCode().name(), ex.getMessage()));
  }

  /**
   * Handles any unexpected exception with a generic 500 response, so internal details are never
   * exposed.
   *
   * @param ex the unexpected exception
   * @return the generic error response
   */
  @ExceptionHandler(Exception.class)
  public ResponseEntity<ErrorResponseDTO> handleGenericException(Exception ex) {
    log.error("Unexpected error: {}", ex.getMessage());
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
        .body(ErrorResponseDTO.of("INTERNAL_ERROR", "Internal server error"));
  }
}
