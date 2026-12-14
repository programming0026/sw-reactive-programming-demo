package com.juniverse.audioconverter.infrastructure.backend;

import com.juniverse.audioconverter.domain.exception.ConversionException;
import com.juniverse.audioconverter.domain.exception.ErrorCodes;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;

/**
 * Turns the errors raised while calling the API into domain exceptions.
 *
 * @author ajuarez
 */
@Component
public class BackendErrorTranslator {
  /** Reads the error bodies sent by the API. */
  private final BackendPayloadParser payloadParser;

  /**
   * Creates the translator.
   *
   * @param payloadParser the parser of API payloads
   */
  public BackendErrorTranslator(BackendPayloadParser payloadParser) {
    this.payloadParser = payloadParser;
  }

  /**
   * Translates an error.
   *
   * @param error the error raised by the HTTP client or by the event handling
   * @return the exception to propagate; domain exceptions are returned as they are
   */
  public ConversionException translate(Throwable error) {
    if (error instanceof ConversionException conversionError) {
      return conversionError;
    }
    if (error instanceof WebClientResponseException responseError) {
      return payloadParser.parseError(
          responseError.getResponseBodyAsString(), "HTTP_" + responseError.getStatusCode().value());
    }
    if (error instanceof WebClientRequestException) {
      return new ConversionException(
          ErrorCodes.BACKEND_UNAVAILABLE, "The conversion service cannot be reached", error);
    }
    return new ConversionException(ErrorCodes.UNEXPECTED_RESPONSE, "Unexpected error", error);
  }
}
