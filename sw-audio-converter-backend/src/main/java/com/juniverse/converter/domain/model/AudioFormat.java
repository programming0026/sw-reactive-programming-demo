package com.juniverse.converter.domain.model;

import com.juniverse.converter.domain.exception.AudioConversionException;
import com.juniverse.converter.domain.exception.ErrorCode;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Audio formats the service can produce.
 *
 * @author ajuarez
 */
public enum AudioFormat {
  MP3,
  WAV,
  OGG,
  AAC,
  FLAC,
  WMA;

  /**
   * Returns the lower-case extension of the format, without the dot.
   *
   * @return the file extension
   */
  public String extension() {
    return name().toLowerCase(Locale.ROOT);
  }

  /**
   * Parses a user supplied format; the value is trimmed and compared case-insensitively.
   *
   * @param value the requested format, for example {@code " MP3 "}
   * @return the matching format
   * @throws AudioConversionException with {@code INVALID_FORMAT} if the format is not supported
   */
  public static AudioFormat from(String value) {
    String normalized = value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    return Arrays.stream(values())
        .filter(format -> format.extension().equals(normalized))
        .findFirst()
        .orElseThrow(
            () ->
                new AudioConversionException(
                    ErrorCode.INVALID_FORMAT,
                    "Unsupported format: '"
                        + normalized
                        + "'. Valid formats: "
                        + supportedExtensions()));
  }

  /**
   * Lists the extensions of every supported format.
   *
   * @return the supported extensions
   */
  public static List<String> supportedExtensions() {
    return Arrays.stream(values()).map(AudioFormat::extension).toList();
  }
}
