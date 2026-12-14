package com.juniverse.audioconverter.domain.exception;

/**
 * Error codes the frontend produces or has to recognize. {@code CONVERSION_FAILED} is defined by
 * the backend; the other backend codes are passed through to the client unchanged.
 *
 * @author ajuarez
 */
public final class ErrorCodes {
  /** The requested output format is not supported. */
  public static final String INVALID_FORMAT = "INVALID_FORMAT";

  /** The file is already in the requested format. */
  public static final String SAME_FORMAT = "SAME_FORMAT";

  /** The conversion service cannot be reached. */
  public static final String BACKEND_UNAVAILABLE = "BACKEND_UNAVAILABLE";

  /** The progress stream ended without a result. */
  public static final String STREAM_INTERRUPTED = "STREAM_INTERRUPTED";

  /** The conversion service answered with unexpected data. */
  public static final String UNEXPECTED_RESPONSE = "UNEXPECTED_RESPONSE";

  /** The conversion service could not convert the file (code defined by the backend). */
  public static final String CONVERSION_FAILED = "CONVERSION_FAILED";

  /** The request is malformed, for example it has no file or format. */
  public static final String BAD_REQUEST = "BAD_REQUEST";

  /** Unexpected failure whose details are not exposed. */
  public static final String INTERNAL_ERROR = "INTERNAL_ERROR";

  /** Constants holder; not meant to be instantiated. */
  private ErrorCodes() {}
}
