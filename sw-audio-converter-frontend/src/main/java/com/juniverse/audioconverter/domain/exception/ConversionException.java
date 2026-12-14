package com.juniverse.audioconverter.domain.exception;

import java.io.Serial;
import lombok.Getter;

/**
 * Signals that an audio conversion or one of its supporting steps failed.
 *
 * @author ajuarez
 */
@Getter
public class ConversionException extends RuntimeException {
  @Serial private static final long serialVersionUID = 1L;

  /**
   * Machine readable code that identifies the error. Returns the machine readable error code.
   *
   * @return the error code
   */
  private final String errorCode;

  /**
   * Creates an exception with an error code and a message.
   *
   * @param errorCode the machine readable error code
   * @param message the human readable description
   */
  public ConversionException(String errorCode, String message) {
    super(message);
    this.errorCode = errorCode;
  }

  /**
   * Creates an exception with an error code, a message and the underlying cause.
   *
   * @param errorCode the machine readable error code
   * @param message the human readable description
   * @param cause the underlying cause
   */
  public ConversionException(String errorCode, String message, Throwable cause) {
    super(message, cause);
    this.errorCode = errorCode;
  }
}
