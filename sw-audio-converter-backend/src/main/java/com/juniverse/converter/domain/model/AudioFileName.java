package com.juniverse.converter.domain.model;

/**
 * A file name that is safe to use inside the temporary directory and in the Content-Disposition
 * header: it has no path segments, control characters or quotes.
 *
 * @author ajuarez
 */
public final class AudioFileName {
  public static final String DEFAULT_FILENAME = "audio";

  private final String value;

  /**
   * Wraps an already sanitized name; use {@link #of(String)} to create one.
   *
   * @param value the sanitized name
   */
  private AudioFileName(String value) {
    this.value = value;
  }

  /**
   * Keeps only the file name (no path) and removes the characters that would allow writing outside
   * the temporary directory or tampering with the Content-Disposition header.
   *
   * @param rawName the name sent by the client, may be {@code null}
   * @return the sanitized name
   */
  public static AudioFileName of(String rawName) {
    if (rawName == null) {
      return new AudioFileName(DEFAULT_FILENAME);
    }
    String name =
        rawName
            .substring(Math.max(rawName.lastIndexOf('/'), rawName.lastIndexOf('\\')) + 1)
            .replaceAll("[\\p{Cntrl}\"<>:|?*]", "_")
            .trim();
    String withoutLeadingDots = name.replaceAll("^\\.+", "");
    if (withoutLeadingDots.isEmpty()) {
      return new AudioFileName(DEFAULT_FILENAME);
    }
    return new AudioFileName(
        name.startsWith(".") ? DEFAULT_FILENAME + "." + withoutLeadingDots : name);
  }

  /**
   * Returns the sanitized name.
   *
   * @return the file name, including its extension
   */
  public String value() {
    return value;
  }

  /**
   * Returns the name of the file converted to the given format.
   *
   * @param format the target format
   * @return the name without its old extension plus the new one
   */
  public String withExtension(AudioFormat format) {
    return value.replaceAll("\\.[^.]+$", "") + "." + format.extension();
  }
}
