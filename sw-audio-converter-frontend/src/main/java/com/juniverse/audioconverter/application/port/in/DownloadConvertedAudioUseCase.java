package com.juniverse.audioconverter.application.port.in;

import org.springframework.core.io.buffer.DataBuffer;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Retrieves a converted file.
 *
 * @author ajuarez
 */
public interface DownloadConvertedAudioUseCase {

  /**
   * Opens a converted file. The download token can only be used once.
   *
   * @param downloadToken the token received when the conversion finished
   * @return the content of the file; it fails with a {@code ConversionException} when the token is
   *     not valid
   */
  Mono<Flux<DataBuffer>> download(String downloadToken);
}
