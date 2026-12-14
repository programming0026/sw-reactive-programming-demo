package com.juniverse.converter.domain.exception;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * @author ajuarez
 */
class AudioConversionExceptionTest {

  /** Verifies that the constructor keeps the error code and the message. */
  @Test
  void constructor_setsErrorCodeAndMessage() {
    AudioConversionException ex =
        new AudioConversionException(ErrorCode.CONVERSION_FAILED, "The conversion failed");
    assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.CONVERSION_FAILED);
    assertThat(ex.getMessage()).isEqualTo("The conversion failed");
    assertThat(ex.getCause()).isNull();
  }

  /** Verifies that the constructor with a cause keeps the error code, message and cause. */
  @Test
  void constructor_withCause_setsCause() {
    RuntimeException cause = new RuntimeException("root cause");
    AudioConversionException ex =
        new AudioConversionException(ErrorCode.FILE_PROCESSING_ERROR, "File error", cause);
    assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.FILE_PROCESSING_ERROR);
    assertThat(ex.getCause()).isEqualTo(cause);
  }

  /** Verifies that all the expected error codes exist. */
  @Test
  void errorCodes_allValuesExist() {
    assertThat(ErrorCode.values())
        .containsExactlyInAnyOrder(
            ErrorCode.CONVERSION_FAILED, ErrorCode.INVALID_FORMAT, ErrorCode.FILE_PROCESSING_ERROR);
  }
}
