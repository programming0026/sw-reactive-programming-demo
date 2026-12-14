package com.juniverse.audioconverter.presentation;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.juniverse.audioconverter.application.port.in.ConvertAudioUseCase;
import com.juniverse.audioconverter.application.port.in.DownloadConvertedAudioUseCase;
import com.juniverse.audioconverter.domain.exception.ConversionException;
import com.juniverse.audioconverter.domain.model.ConversionProgress;
import com.juniverse.audioconverter.domain.model.ConversionResult;
import com.juniverse.audioconverter.presentation.web.ApiExceptionHandler;
import com.juniverse.audioconverter.presentation.web.ConversionApiController;
import com.juniverse.audioconverter.presentation.web.ConversionEventMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DefaultDataBufferFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.function.BodyInserters;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Tests of {@link ConversionApiController} and {@link ApiExceptionHandler} without starting a
 * server.
 *
 * @author ajuarez
 */
class ConversionApiControllerTest {
  /** Mocked conversion use case. */
  private final ConvertAudioUseCase convertUseCase = mock(ConvertAudioUseCase.class);

  /** Mocked download use case. */
  private final DownloadConvertedAudioUseCase downloadUseCase =
      mock(DownloadConvertedAudioUseCase.class);

  /** Client bound to the controller, rebuilt before each test. */
  private WebTestClient client;

  /** Builds the client with the controller and its error handler. */
  @BeforeEach
  void setUp() {
    client =
        WebTestClient.bindToController(
                new ConversionApiController(
                    convertUseCase, downloadUseCase, new ConversionEventMapper()))
            .controllerAdvice(new ApiExceptionHandler())
            .build();
  }

  /**
   * Builds a multipart body with a small audio file.
   *
   * @return the body to send
   */
  private BodyInserters.MultipartInserter audioFile() {
    MultipartBodyBuilder builder = new MultipartBodyBuilder();
    builder
        .part("file", new ByteArrayResource(new byte[] {1, 2, 3}))
        .filename("song.wav")
        .contentType(MediaType.APPLICATION_OCTET_STREAM);
    return BodyInserters.fromMultipartData(builder.build());
  }

  /** Progress and completion events reach the client as server-sent events. */
  @Test
  void streamsProgressAndCompletion() {
    when(convertUseCase.convert(any(), any()))
        .thenReturn(
            Flux.just(new ConversionProgress(40), new ConversionResult("song.mp3", "token-1")));

    String body =
        client
            .post()
            .uri("/api/convert?format=MP3")
            .contentType(MediaType.MULTIPART_FORM_DATA)
            .accept(MediaType.TEXT_EVENT_STREAM)
            .body(audioFile())
            .exchange()
            .expectStatus()
            .isOk()
            .returnResult(String.class)
            .getResponseBody()
            .collectList()
            .map(lines -> String.join("\n", lines))
            .block();

    assertTrue(body.contains("\"progress\":40.0"));
    assertTrue(body.contains("\"downloadToken\":\"token-1\""));
  }

  /**
   * A failure after the first event is sent as an {@code error} event, since the HTTP status can no
   * longer change.
   */
  @Test
  void reportsFailuresAfterTheStreamStartedAsAnErrorEvent() {
    when(convertUseCase.convert(any(), any()))
        .thenReturn(
            Flux.concat(
                Flux.just(new ConversionProgress(10)),
                Flux.error(new ConversionException("CONVERSION_FAILED", "Invalid argument"))));

    String body =
        client
            .post()
            .uri("/api/convert?format=mp3")
            .contentType(MediaType.MULTIPART_FORM_DATA)
            .accept(MediaType.TEXT_EVENT_STREAM)
            .body(audioFile())
            .exchange()
            .expectStatus()
            .isOk()
            .returnResult(String.class)
            .getResponseBody()
            .collectList()
            .map(lines -> String.join("\n", lines))
            .block();

    assertTrue(body.contains("CONVERSION_FAILED"));
    assertTrue(body.contains("Invalid argument"));
  }

  /** An unsupported output format answers 400 with the {@code INVALID_FORMAT} code. */
  @Test
  void rejectsAnUnsupportedFormatWithBadRequest() {
    client
        .post()
        .uri("/api/convert?format=xyz")
        .contentType(MediaType.MULTIPART_FORM_DATA)
        .body(audioFile())
        .exchange()
        .expectStatus()
        .isBadRequest()
        .expectBody()
        .jsonPath("$.errorCode")
        .isEqualTo("INVALID_FORMAT");
  }

  /** A download answers with the file content and an attachment header. */
  @Test
  void downloadsTheFileAsAnAttachment() {
    DataBuffer buffer = new DefaultDataBufferFactory().wrap(new byte[] {9, 9});
    when(downloadUseCase.download("abc")).thenReturn(Mono.just(Flux.just(buffer)));

    client
        .get()
        .uri("/api/download/abc?filename=song.mp3")
        .exchange()
        .expectStatus()
        .isOk()
        .expectHeader()
        .value(HttpHeaders.CONTENT_DISPOSITION, value -> value.contains("song.mp3"))
        .expectBody(byte[].class)
        .isEqualTo(new byte[] {9, 9});
  }

  /** An invalid download token answers with the error of the API. */
  @Test
  void mapsAnInvalidTokenToAnErrorResponse() {
    when(downloadUseCase.download("bad"))
        .thenReturn(Mono.error(new ConversionException("FILE_PROCESSING_ERROR", "Invalid token")));

    client
        .get()
        .uri("/api/download/bad")
        .exchange()
        .expectStatus()
        .is5xxServerError()
        .expectBody()
        .jsonPath("$.errorCode")
        .isEqualTo("FILE_PROCESSING_ERROR");
  }
}
