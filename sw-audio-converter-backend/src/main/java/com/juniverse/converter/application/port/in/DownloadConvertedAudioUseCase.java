package com.juniverse.converter.application.port.in;

import com.juniverse.converter.application.model.ConvertedAudio;
import reactor.core.publisher.Mono;

/**
 * @author ajuarez
 */
public interface DownloadConvertedAudioUseCase {
  /**
   * Consumes a single-use download token and returns the converted file.
   *
   * @param token the token received when the conversion completed
   * @return the converted file; it fails with {@code FILE_PROCESSING_ERROR} if the token is
   *     invalid, expired or already used
   */
  Mono<ConvertedAudio> download(String token);
}
