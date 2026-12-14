package com.juniverse.audioconverter.application.port.out;

import org.springframework.core.io.buffer.DataBuffer;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Access to the converted files kept by the remote service.
 *
 * @author ajuarez
 */
public interface ConvertedAudioGateway {

  /**
   * Opens the converted file that belongs to a download token.
   *
   * @param downloadToken the single-use token
   * @return the content of the file, emitted once the remote service accepted the token
   */
  Mono<Flux<DataBuffer>> fetch(String downloadToken);
}
