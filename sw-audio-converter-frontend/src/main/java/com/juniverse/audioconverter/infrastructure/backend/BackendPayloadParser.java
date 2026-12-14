package com.juniverse.audioconverter.infrastructure.backend;

import com.juniverse.audioconverter.domain.exception.ConversionException;
import com.juniverse.audioconverter.domain.exception.ErrorCodes;
import com.juniverse.audioconverter.domain.model.ConversionProgress;
import com.juniverse.audioconverter.domain.model.ConversionResult;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Reads the JSON payloads sent by the audio converter API.
 *
 * @author ajuarez
 */
@Component
public class BackendPayloadParser {
  /** Prefix of the data lines of a server-sent event. */
  private static final String DATA_PREFIX = "data:";

  /** JSON reader shared by all parsing methods. */
  private final JsonMapper jsonMapper;

  /**
   * Creates the parser.
   *
   * @param jsonMapper the JSON mapper
   */
  public BackendPayloadParser(JsonMapper jsonMapper) {
    this.jsonMapper = jsonMapper;
  }

  /**
   * Reads the data of a {@code progress} event.
   *
   * @param json for example {@code {"progress":25.4}}
   * @return the progress, clamped between 0 and 100
   */
  public ConversionProgress parseProgress(String json) {
    JsonNode progress = readTree(json).path("progress");
    if (!progress.isNumber()) {
      throw new ConversionException(ErrorCodes.UNEXPECTED_RESPONSE, "Invalid progress event");
    }
    return new ConversionProgress(Math.clamp(progress.asDouble(), 0.0, 100.0));
  }

  /**
   * Reads the data of a {@code complete} event.
   *
   * @param json for example {@code {"filename":"a.mp3","downloadToken":"..."}}
   * @return the converted file reference
   */
  public ConversionResult parseResult(String json) {
    JsonNode root = readTree(json);
    String fileName = root.path("filename").asString("");
    String token = root.path("downloadToken").asString("");
    if (fileName.isBlank() || token.isBlank()) {
      throw new ConversionException(ErrorCodes.UNEXPECTED_RESPONSE, "Invalid complete event");
    }
    return new ConversionResult(fileName, token);
  }

  /**
   * Reads an error body. The API sends some errors framed as a server-sent event, as in {@code
   * data: {"errorCode":...}}, so that framing is removed first.
   *
   * @param json for example {@code {"errorCode":"INVALID_FORMAT","message":"..."}}
   * @param fallbackCode the code to use when the body has none
   * @return the exception that describes the error
   */
  public ConversionException parseError(String json, String fallbackCode) {
    try {
      JsonNode root = readTree(unwrapEvent(json));
      String code = root.path("errorCode").asString(fallbackCode);
      String message = root.path("message").asString("");
      return new ConversionException(code, message.isBlank() ? "Unknown error" : message);
    } catch (RuntimeException e) {
      return new ConversionException(fallbackCode, "Unknown error");
    }
  }

  /**
   * Extracts the JSON of a body that may be framed as a server-sent event.
   *
   * @param body the response body, may be {@code null}
   * @return the JSON text
   */
  private String unwrapEvent(String body) {
    if (body == null) {
      return "";
    }
    return body.lines()
        .filter(line -> line.startsWith(DATA_PREFIX))
        .map(line -> line.substring(DATA_PREFIX.length()).strip())
        .findFirst()
        .orElse(body);
  }

  /**
   * Parses a JSON text, treating {@code null} as empty.
   *
   * @param json the JSON text
   * @return the parsed tree
   */
  private JsonNode readTree(String json) {
    return jsonMapper.readTree(json == null ? "" : json);
  }
}
