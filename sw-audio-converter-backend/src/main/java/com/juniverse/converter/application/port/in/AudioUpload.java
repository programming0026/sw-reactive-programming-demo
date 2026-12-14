package com.juniverse.converter.application.port.in;

import java.nio.file.Path;
import reactor.core.publisher.Mono;

/**
 * An audio file received from a client, independent of the web framework.
 *
 * @author ajuarez
 */
public interface AudioUpload {
  /**
   * Returns the name the client gave to the file; it is not sanitized.
   *
   * @return the original file name
   */
  String filename();

  /**
   * Saves the upload to disk.
   *
   * @param destination the file to write
   * @return a signal that completes when the file is saved
   */
  Mono<Void> transferTo(Path destination);
}
