package com.juniverse.audioconverter.domain.model;

import java.util.Locale;
import java.util.Optional;
import lombok.Getter;

/**
 * Audio formats supported by the conversion API.
 *
 * @author ajuarez
 */
@Getter
public enum AudioFormat {
  MP3("mp3"),
  WAV("wav"),
  OGG("ogg"),
  AAC("aac"),
  FLAC("flac"),
  WMA("wma");

  /**
   * File extension that the API expects, in lowercase and without the dot. Returns the lowercase
   * extension that the API expects as the parameter.
   *
   * @return the file extension without the leading dot
   */
  private final String extension;

  /**
   * Creates a format.
   *
   * @param extension the file extension, in lower case and without the dot
   */
  AudioFormat(String extension) {
    this.extension = extension;
  }

  /**
   * Returns the label shown to the user.
   *
   * @return the uppercase format name
   */
  public String getLabel() {
    return name();
  }

  /**
   * Finds a format by its extension, ignoring case and surrounding spaces.
   *
   * @param value the extension, may be {@code null}
   * @return the matching format, or empty when it is not supported
   */
  public static Optional<AudioFormat> fromExtension(String value) {
    if (value == null) {
      return Optional.empty();
    }
    String candidate = value.strip().toLowerCase(Locale.ROOT);
    for (AudioFormat format : values()) {
      if (format.extension.equals(candidate)) {
        return Optional.of(format);
      }
    }
    return Optional.empty();
  }

  /**
   * Detects the format of a file from its name.
   *
   * @param fileName the file name, may be {@code null}
   * @return the matching format, or empty when the extension is unknown
   */
  public static Optional<AudioFormat> fromFileName(String fileName) {
    if (fileName == null) {
      return Optional.empty();
    }
    int dotIndex = fileName.lastIndexOf('.');
    if (dotIndex < 0 || dotIndex == fileName.length() - 1) {
      return Optional.empty();
    }
    return fromExtension(fileName.substring(dotIndex + 1));
  }
}
