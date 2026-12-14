package com.juniverse.converter.application.port.out;

import java.nio.file.Path;
import org.springframework.core.io.buffer.DataBuffer;
import reactor.core.publisher.Flux;

/**
 * @author ajuarez
 */
public interface FileContentReader {
  /**
   * Streams a file and deletes {@code pathToDelete} when the stream ends (completes, fails or is
   * cancelled).
   *
   * @param file the file to read
   * @param pathToDelete the file or directory to delete afterwards
   * @return the file content as data buffers
   */
  Flux<DataBuffer> readAndDelete(Path file, Path pathToDelete);
}
