package com.juniverse.audioconverter.presentation.web;

/**
 * Cleans file names that come from the user before they are used or echoed back.
 *
 * @author ajuarez
 */
public final class FileNames {
  /** Name used when the received one is empty or unsafe. */
  private static final String FALLBACK_NAME = "audio";

  /** Utility class; not meant to be instantiated. */
  private FileNames() {}

  /**
   * Removes path segments, control characters and quotes from a file name.
   *
   * @param fileName the original name, may be {@code null}
   * @return a name that is safe to use in a header or on disk
   */
  public static String sanitize(String fileName) {
    String name = fileName == null ? "" : fileName.replace('\\', '/');
    name = name.substring(name.lastIndexOf('/') + 1).replaceAll("[\\p{Cntrl}\"]", "").strip();
    return name.isEmpty() || name.equals("..") ? FALLBACK_NAME : name;
  }
}
