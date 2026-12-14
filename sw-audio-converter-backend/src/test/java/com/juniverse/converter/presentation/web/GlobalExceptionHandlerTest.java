package com.juniverse.converter.presentation.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.juniverse.converter.domain.exception.AudioConversionException;
import com.juniverse.converter.domain.exception.ErrorCode;
import com.juniverse.converter.presentation.web.dto.ErrorResponseDTO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/**
 * @author ajuarez
 */
class GlobalExceptionHandlerTest {

  private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

  /** Verifies that INVALID_FORMAT is mapped to 400. */
  @Test
  void handleAudioConversionException_INVALID_FORMAT_returns400() {
    AudioConversionException ex =
        new AudioConversionException(ErrorCode.INVALID_FORMAT, "Invalid format: xyz");
    ResponseEntity<ErrorResponseDTO> response = handler.handleAudioConversionException(ex);
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().errorCode()).isEqualTo("INVALID_FORMAT");
    assertThat(response.getBody().message()).isEqualTo("Invalid format: xyz");
    assertThat(response.getBody().timestamp()).isNotNull();
  }

  /** Verifies that CONVERSION_FAILED is mapped to 422. */
  @Test
  void handleAudioConversionException_CONVERSION_FAILED_returns422() {
    AudioConversionException ex =
        new AudioConversionException(ErrorCode.CONVERSION_FAILED, "Conversion failed");
    ResponseEntity<ErrorResponseDTO> response = handler.handleAudioConversionException(ex);
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().errorCode()).isEqualTo("CONVERSION_FAILED");
  }

  /** Verifies that FILE_PROCESSING_ERROR is mapped to 500. */
  @Test
  void handleAudioConversionException_FILE_PROCESSING_ERROR_returns500() {
    AudioConversionException ex =
        new AudioConversionException(ErrorCode.FILE_PROCESSING_ERROR, "Processing error");
    ResponseEntity<ErrorResponseDTO> response = handler.handleAudioConversionException(ex);
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().errorCode()).isEqualTo("FILE_PROCESSING_ERROR");
  }

  /**
   * Verifies that every error code produces a response body.
   *
   * @param errorCode the error code under test
   */
  @ParameterizedTest
  @EnumSource(ErrorCode.class)
  void handleAudioConversionException_bodyIsNeverNull(ErrorCode errorCode) {
    AudioConversionException ex = new AudioConversionException(errorCode, "message");
    ResponseEntity<ErrorResponseDTO> response = handler.handleAudioConversionException(ex);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().errorCode()).isEqualTo(errorCode.name());
    assertThat(response.getBody().timestamp()).isNotNull();
  }

  /** Verifies that an unexpected exception is mapped to 500 with the generic message. */
  @Test
  void handleGenericException_returns500WithGenericMessage() {
    Exception ex = new Exception("unexpected internal error");
    ResponseEntity<ErrorResponseDTO> response = handler.handleGenericException(ex);
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().errorCode()).isEqualTo("INTERNAL_ERROR");
    assertThat(response.getBody().message()).isEqualTo("Internal server error");
  }

  /** Verifies that the message of an unexpected exception is not exposed to the client. */
  @Test
  void handleGenericException_doesNotExposeInternalDetails() {
    Exception ex = new Exception("sensitive system details");
    ResponseEntity<ErrorResponseDTO> response = handler.handleGenericException(ex);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().message()).doesNotContain("sensitive system details");
  }
}
