package com.juniverse.converter.presentation.web.upload;

import com.juniverse.converter.application.port.in.AudioUpload;
import java.nio.file.Path;
import lombok.RequiredArgsConstructor;
import org.springframework.http.codec.multipart.FilePart;
import reactor.core.publisher.Mono;

/**
 * Adapts a WebFlux {@link FilePart} to the {@link AudioUpload} the use cases expect.
 *
 * @author ajuarez
 */
@RequiredArgsConstructor
public class FilePartAudioUpload implements AudioUpload {

  private final FilePart filePart;

  @Override
  public String filename() {
    return filePart.filename();
  }

  @Override
  public Mono<Void> transferTo(Path destination) {
    return filePart.transferTo(destination);
  }
}
