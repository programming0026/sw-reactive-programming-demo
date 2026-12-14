package com.juniverse.audioconverter.application.service;

import com.juniverse.audioconverter.application.port.in.DownloadConvertedAudioUseCase;
import com.juniverse.audioconverter.application.port.out.ConvertedAudioGateway;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Retrieves converted files from the remote service.
 *
 * @author ajuarez
 */
@Service
public class DownloadConvertedAudioService implements DownloadConvertedAudioUseCase {
  /** Remote storage of the converted files. */
  private final ConvertedAudioGateway convertedAudioGateway;

  /**
   * Creates the service.
   *
   * @param convertedAudioGateway the remote storage of converted files
   */
  public DownloadConvertedAudioService(ConvertedAudioGateway convertedAudioGateway) {
    this.convertedAudioGateway = convertedAudioGateway;
  }

  /** {@inheritDoc} */
  @Override
  public Mono<Flux<DataBuffer>> download(String downloadToken) {
    return convertedAudioGateway.fetch(downloadToken);
  }
}
