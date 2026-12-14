package com.juniverse.audioconverter.infrastructure.backend;

import com.juniverse.audioconverter.application.port.out.ConvertedAudioGateway;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Downloads converted files from the API as a stream, without loading them into memory.
 *
 * @author ajuarez
 */
@Component
public class WebClientConvertedAudioGateway implements ConvertedAudioGateway {
  /** API path of the download endpoint. */
  private static final String DOWNLOAD_PATH = "/audio/download/{token}";

  /** Reactive client pointing at the API. */
  private final WebClient webClient;

  /** Translates client errors into domain exceptions. */
  private final BackendErrorTranslator errorTranslator;

  /**
   * Creates the gateway.
   *
   * @param converterApiWebClient the client pointing at the API
   * @param errorTranslator the translator of client errors
   */
  public WebClientConvertedAudioGateway(
      WebClient converterApiWebClient, BackendErrorTranslator errorTranslator) {
    this.webClient = converterApiWebClient;
    this.errorTranslator = errorTranslator;
  }

  /** {@inheritDoc} */
  @Override
  public Mono<Flux<DataBuffer>> fetch(String downloadToken) {
    return webClient
        .get()
        .uri(DOWNLOAD_PATH, downloadToken)
        .accept(MediaType.APPLICATION_OCTET_STREAM, MediaType.APPLICATION_JSON)
        .retrieve()
        .toEntityFlux(DataBuffer.class)
        .map(ResponseEntity::getBody)
        .onErrorMap(errorTranslator::translate);
  }
}
