package com.juniverse.converter.application.port.out;

import java.nio.file.Path;
import java.util.Optional;

/**
 * @author ajuarez
 */
public interface DownloadTokenStore {
  /**
   * Registers a converted file and returns a single-use download token.
   *
   * @param filePath the converted file
   * @return the download token
   */
  String register(Path filePath);

  /**
   * Consumes a download token.
   *
   * @param token the download token
   * @return the file path, or empty if the token is unknown, expired or already used
   */
  Optional<Path> retrieve(String token);
}
