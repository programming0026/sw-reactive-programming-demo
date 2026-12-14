package com.juniverse.audioconverter.infrastructure.backend;

import com.juniverse.audioconverter.application.port.out.AudioConversionGateway;
import com.juniverse.audioconverter.domain.exception.ConversionException;
import com.juniverse.audioconverter.domain.exception.ErrorCodes;
import com.juniverse.audioconverter.domain.model.AudioFormat;
import com.juniverse.audioconverter.domain.model.AudioSource;
import com.juniverse.audioconverter.domain.model.ConversionEvent;
import com.juniverse.audioconverter.domain.model.ConversionResult;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.ResolvableType;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Converts audio through the streaming endpoint of the API. Cancelling the subscription closes the
 * connection, which makes the API abort the encoder and delete its temporary files.
 *
 * @author ajuarez
 */
@Component
public class WebClientAudioConversionGateway implements AudioConversionGateway {
  /** API path of the streaming conversion endpoint. */
  private static final String CONVERT_PATH = "/audio/convert/stream";

  /** Name of the event that reports progress. */
  private static final String PROGRESS_EVENT = "progress";

  /** Name of the event that reports the finished conversion. */
  private static final String COMPLETE_EVENT = "complete";

  /** Type of the events received from the stream. */
  private static final ParameterizedTypeReference<ServerSentEvent<String>> EVENT_TYPE =
      ParameterizedTypeReference.forType(
          ResolvableType.forClassWithGenerics(ServerSentEvent.class, String.class).getType());

  /** Reactive client pointing at the API. */
  private final WebClient webClient;

  /** Reads the payload of each event. */
  private final BackendPayloadParser payloadParser;

  /** Translates client errors into domain exceptions. */
  private final BackendErrorTranslator errorTranslator;

  /**
   * Creates the gateway.
   *
   * @param converterApiWebClient the client pointing at the API
   * @param payloadParser the parser of event payloads
   * @param errorTranslator the translator of client errors
   */
  public WebClientAudioConversionGateway(
      WebClient converterApiWebClient,
      BackendPayloadParser payloadParser,
      BackendErrorTranslator errorTranslator) {
    this.webClient = converterApiWebClient;
    this.payloadParser = payloadParser;
    this.errorTranslator = errorTranslator;
  }

  /** {@inheritDoc} */
  @Override
  public Flux<ConversionEvent> convert(AudioSource source, AudioFormat targetFormat) {
    return Flux.defer(
        () -> {
          AtomicBoolean completed = new AtomicBoolean(false);
          return webClient
              .post()
              .uri(
                  uriBuilder ->
                      uriBuilder
                          .path(CONVERT_PATH)
                          .queryParam("format", targetFormat.getExtension())
                          .build())
              .contentType(MediaType.MULTIPART_FORM_DATA)
              .accept(MediaType.TEXT_EVENT_STREAM, MediaType.APPLICATION_JSON)
              .body(BodyInserters.fromMultipartData(buildMultipartBody(source).build()))
              .retrieve()
              .bodyToFlux(EVENT_TYPE)
              .mapNotNull(this::toConversionEvent)
              .doOnNext(
                  event -> completed.set(completed.get() || event instanceof ConversionResult))
              .concatWith(Mono.defer(() -> failIfNotCompleted(completed)))
              .onErrorMap(errorTranslator::translate);
        });
  }

  /**
   * Translates a server-sent event of the API into a domain event.
   *
   * @param event the event received from the API
   * @return the domain event, or {@code null} for events that are not relevant
   */
  private ConversionEvent toConversionEvent(ServerSentEvent<String> event) {
    if (PROGRESS_EVENT.equals(event.event())) {
      return payloadParser.parseProgress(event.data());
    }
    if (COMPLETE_EVENT.equals(event.event())) {
      return payloadParser.parseResult(event.data());
    }
    return null;
  }

  /**
   * Fails when the stream ended without a {@code complete} event.
   *
   * @param completed whether the {@code complete} event was received
   * @return an empty publisher when completed, otherwise an error
   */
  private Mono<ConversionEvent> failIfNotCompleted(AtomicBoolean completed) {
    if (completed.get()) {
      return Mono.empty();
    }
    return Mono.error(
        new ConversionException(
            ErrorCodes.STREAM_INTERRUPTED, "The conversion ended before it was completed"));
  }

  /**
   * Builds the multipart body that carries the file as a stream.
   *
   * @param source the file to send
   * @return the body builder
   */
  private MultipartBodyBuilder buildMultipartBody(AudioSource source) {
    MultipartBodyBuilder builder = new MultipartBodyBuilder();
    builder
        .asyncPart("file", source.content(), DataBuffer.class)
        .filename(source.fileName())
        .contentType(MediaType.APPLICATION_OCTET_STREAM);
    return builder;
  }
}
