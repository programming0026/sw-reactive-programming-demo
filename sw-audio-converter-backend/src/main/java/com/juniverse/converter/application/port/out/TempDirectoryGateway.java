package com.juniverse.converter.application.port.out;

import java.nio.file.Path;
import reactor.core.publisher.Mono;

/**
 * @author ajuarez
 */
public interface TempDirectoryGateway {
  /**
   * Creates a new temporary directory without blocking the current thread. An I/O failure is
   * reported as an {@code AudioConversionException} with {@code FILE_PROCESSING_ERROR}.
   *
   * @return the created directory
   */
  Mono<Path> create();

  /**
   * Deletes a file or directory (recursively), only if it is inside the temporary base directory.
   * Blocking operation.
   *
   * @param path the path to delete
   */
  void delete(Path path);

  /**
   * Deletes a file or directory without blocking the current thread.
   *
   * @param path the path to delete
   */
  void deleteAsync(Path path);
}
