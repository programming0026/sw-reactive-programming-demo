package com.juniverse.converter.domain.exception;

import java.io.Serial;
import lombok.Getter;

/**
 * @author ajuarez
 */
@Getter
public class AudioConversionException extends RuntimeException {
  @Serial private static final long serialVersionUID = 1L;

  private final ErrorCode errorCode;

  /**
   * Creates an exception with an error code and a message.
   *
   * @param errorCode the error code
   * @param message the error message
   */
  public AudioConversionException(ErrorCode errorCode, String message) {
    super(message);
    this.errorCode = errorCode;
  }

  /**
   * Creates an exception with an error code, a message and the underlying cause.
   *
   * @param errorCode the error code
   * @param message the error message
   * @param cause the underlying cause
   */
  public AudioConversionException(ErrorCode errorCode, String message, Throwable cause) {
    super(message, cause);
    this.errorCode = errorCode;
  }
}
