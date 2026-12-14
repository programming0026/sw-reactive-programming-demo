package com.juniverse.converter.infrastructure.storage;

import com.juniverse.converter.application.port.out.FileContentReader;
import com.juniverse.converter.application.port.out.TempDirectoryGateway;
import java.nio.file.Path;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.core.io.buffer.DefaultDataBufferFactory;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

/**
 * @author ajuarez
 */
@Component
@RequiredArgsConstructor
public class DataBufferFileContentReader implements FileContentReader {

  private static final int BUFFER_SIZE = 64 * 1024;

  private final TempDirectoryGateway tempDirectoryGateway;

  /**
   * Reads the file as a stream and deletes {@code pathToDelete} when reading ends, whether it
   * completes, fails or is cancelled by the client.
   */
  @Override
  public Flux<DataBuffer> readAndDelete(Path file, Path pathToDelete) {
    return DataBufferUtils.read(file, DefaultDataBufferFactory.sharedInstance, BUFFER_SIZE)
        .doFinally(signal -> tempDirectoryGateway.deleteAsync(pathToDelete));
  }
}
