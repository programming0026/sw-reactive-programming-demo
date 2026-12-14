package com.juniverse.converter.domain.model;

import java.nio.file.Path;
import java.time.Instant;

/**
 * A converted file waiting to be downloaded.
 *
 * @author ajuarez
 */
public record DownloadEntry(Path path, Instant expiresAt) {
  /**
   * Tells whether the download token has expired.
   *
   * @param now the instant to compare against
   * @return {@code true} if {@code now} is after the expiration instant
   */
  public boolean isExpired(Instant now) {
    return now.isAfter(expiresAt);
  }
}
