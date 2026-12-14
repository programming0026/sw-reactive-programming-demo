package com.juniverse.audioconverter.infrastructure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.juniverse.audioconverter.domain.exception.ConversionException;
import com.juniverse.audioconverter.domain.exception.ErrorCodes;
import com.juniverse.audioconverter.domain.model.ConversionProgress;
import com.juniverse.audioconverter.domain.model.ConversionResult;
import com.juniverse.audioconverter.infrastructure.backend.BackendPayloadParser;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/**
 * Tests of {@link BackendPayloadParser}: progress, result and error payloads of the API.
 *
 * @author ajuarez
 */
class BackendPayloadParserTest {
  /** Parser under test, with a real JSON mapper. */
  private final BackendPayloadParser parser =
      new BackendPayloadParser(JsonMapper.builder().build());

  /** A progress payload becomes a progress event. */
  @Test
  void readsProgress() {
    assertEquals(new ConversionProgress(25.4), parser.parseProgress("{\"progress\":25.4}"));
  }

  /** A progress above 100 is reduced to 100. */
  @Test
  void clampsProgressToTheValidRange() {
    assertEquals(new ConversionProgress(100), parser.parseProgress("{\"progress\":140}"));
  }

  /** A progress payload without a number fails with {@code UNEXPECTED_RESPONSE}. */
  @Test
  void rejectsProgressWithoutANumber() {
    ConversionException error =
        assertThrows(ConversionException.class, () -> parser.parseProgress("{}"));
    assertEquals(ErrorCodes.UNEXPECTED_RESPONSE, error.getErrorCode());
  }

  /** A complete payload becomes a result with the file name and token. */
  @Test
  void readsTheResult() {
    assertEquals(
        new ConversionResult("a.mp3", "token"),
        parser.parseResult("{\"filename\":\"a.mp3\",\"downloadToken\":\"token\"}"));
  }

  /** A complete payload without a token is rejected. */
  @Test
  void rejectsAnIncompleteResult() {
    assertThrows(ConversionException.class, () -> parser.parseResult("{\"filename\":\"a.mp3\"}"));
  }

  /** The code and message of a JSON error body are kept. */
  @Test
  void readsAnErrorBody() {
    ConversionException error =
        parser.parseError("{\"errorCode\":\"CONVERSION_FAILED\",\"message\":\"Bad\"}", "HTTP_422");
    assertEquals("CONVERSION_FAILED", error.getErrorCode());
    assertEquals("Bad", error.getMessage());
  }

  /** An error body framed as {@code data: {...}} is unwrapped before it is read. */
  @Test
  void readsAnErrorBodyFramedAsAServerSentEvent() {
    ConversionException error =
        parser.parseError(
            "data: {\"errorCode\":\"CONVERSION_FAILED\",\"message\":\"Invalid argument\"}\n\n",
            "HTTP_422");
    assertEquals("CONVERSION_FAILED", error.getErrorCode());
    assertEquals("Invalid argument", error.getMessage());
  }

  /** A body that is not JSON produces an exception with the fallback code. */
  @Test
  void usesTheFallbackCodeWhenTheBodyIsNotJson() {
    ConversionException error = parser.parseError("<html>", "HTTP_502");
    assertEquals("HTTP_502", error.getErrorCode());
  }
}
