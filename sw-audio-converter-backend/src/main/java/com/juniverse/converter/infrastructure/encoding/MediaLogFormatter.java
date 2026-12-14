package com.juniverse.converter.infrastructure.encoding;

/**
 * Formats durations, sizes and progress bars for the logs.
 *
 * @author ajuarez
 */
final class MediaLogFormatter {
  private static final int PROGRESS_BAR_LENGTH = 30;

  /** Utility class; not meant to be instantiated. */
  private MediaLogFormatter() {}

  /**
   * Formats an elapsed time.
   *
   * @param milliseconds the duration in milliseconds
   * @return for example {@code 2m 5s} or {@code 45s}
   */
  static String formatTime(long milliseconds) {
    long seconds = milliseconds / 1000;
    long minutes = seconds / 60;
    seconds %= 60;
    if (minutes > 0) {
      return String.format("%dm %ds", minutes, seconds);
    }
    return String.format("%ds", seconds);
  }

  /**
   * Formats a size in bytes with the closest unit.
   *
   * @param bytes the size in bytes
   * @return for example {@code 512 B} or {@code 1.5 MB}
   */
  static String formatFileSize(long bytes) {
    if (bytes < 1024) {
      return bytes + " B";
    }
    int exp = (int) (Math.log((double) bytes) / Math.log(1024));
    String prefix = "KMGTPE".charAt(exp - 1) + "";
    return String.format("%.1f %sB", bytes / Math.pow(1024, exp), prefix);
  }

  /**
   * Formats a media duration as {@code mm:ss}, or {@code hh:mm:ss} when it exceeds one hour.
   *
   * @param durationMs the duration in milliseconds
   * @return the formatted duration
   */
  static String formatDuration(long durationMs) {
    if (durationMs <= 0) {
      return "00:00";
    }
    long seconds = durationMs / 1000;
    long minutes = seconds / 60;
    long hours = minutes / 60;
    seconds %= 60;
    minutes %= 60;
    if (hours > 0) {
      return String.format("%02d:%02d:%02d", hours, minutes, seconds);
    }
    return String.format("%02d:%02d", minutes, seconds);
  }

  /**
   * Builds a 30-character text progress bar.
   *
   * @param percentage the progress (0-100)
   * @return the progress bar
   */
  static String createProgressBar(double percentage) {
    int filled = (int) (PROGRESS_BAR_LENGTH * percentage / 100.0);
    StringBuilder bar = new StringBuilder("[");
    for (int i = 0; i < PROGRESS_BAR_LENGTH; i++) {
      if (i < filled) {
        bar.append("=");
      } else if (i == filled && percentage % (100.0 / PROGRESS_BAR_LENGTH) > 0) {
        bar.append("==");
      } else {
        bar.append("-");
      }
    }
    bar.append("]");
    return bar.toString();
  }

  /**
   * Describes the size change between the source and the converted file.
   *
   * @param ratio the converted size divided by the source size
   * @return for example {@code Compression ratio: 0.50 (50.0% reduction)}
   */
  static String describeSizeChange(double ratio) {
    if (ratio < 1.0) {
      return String.format("Compression ratio: %.2f (%.1f%% reduction)", ratio, (1 - ratio) * 100);
    }
    if (ratio > 1.0) {
      return String.format("Compression ratio: %.2f (%.1f%% increase)", ratio, (ratio - 1) * 100);
    }
    return "Size change: 0.0% (no change)";
  }
}
