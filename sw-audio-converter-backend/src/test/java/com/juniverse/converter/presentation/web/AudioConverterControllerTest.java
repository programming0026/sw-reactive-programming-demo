package com.juniverse.converter.presentation.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.juniverse.converter.application.port.out.AudioEncoder;
import com.juniverse.converter.application.service.ConvertAudioService;
import com.juniverse.converter.application.service.DownloadConvertedAudioService;
import com.juniverse.converter.domain.exception.AudioConversionException;
import com.juniverse.converter.domain.exception.ErrorCode;
import com.juniverse.converter.domain.model.AudioFormat;
import com.juniverse.converter.infrastructure.storage.DataBufferFileContentReader;
import com.juniverse.converter.infrastructure.storage.InMemoryDownloadTokenStore;
import com.juniverse.converter.infrastructure.storage.LocalTempDirectoryGateway;
import com.juniverse.converter.presentation.web.mapper.ConversionEventMapper;
import com.juniverse.converter.presentation.web.mapper.DownloadResponseMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.function.BodyInserters;
import reactor.core.publisher.Flux;

/**
 * Exercises the controller with the real use cases and temporary-file adapters; only the encoder is
 * mocked, so no real audio encoding takes place.
 *
 * @author ajuarez
 */
@ExtendWith(MockitoExtension.class)
class AudioConverterControllerTest {

  /**
   * Extracts the download token from the "complete" SSE event; it has no leading or trailing
   * wildcards, so it matches in linear time.
   */
  private static final Pattern DOWNLOAD_TOKEN_PATTERN =
      Pattern.compile("\"downloadToken\":\"([^\"]+)\"");

  /** Mocked encoder. */
  @Mock private AudioEncoder audioEncoder;

  /** Base directory where the use cases create their temporary files. */
  @TempDir private Path baseDir;

  /** Client bound to the controller, used to send the requests. */
  private WebTestClient webTestClient;

  /** Wires the controller with the real use cases and temporary-file adapters. */
  @BeforeEach
  void setUp() {
    LocalTempDirectoryGateway tempDirectoryGateway =
        new LocalTempDirectoryGateway(baseDir, Duration.ofHours(1));
    InMemoryDownloadTokenStore tokenStore =
        new InMemoryDownloadTokenStore(tempDirectoryGateway, Duration.ofMinutes(10));
    DataBufferFileContentReader fileContentReader =
        new DataBufferFileContentReader(tempDirectoryGateway);
    AudioConverterController controller =
        new AudioConverterController(
            new ConvertAudioService(
                audioEncoder, tempDirectoryGateway, fileContentReader, tokenStore),
            new DownloadConvertedAudioService(tokenStore, tempDirectoryGateway, fileContentReader),
            new ConversionEventMapper(),
            new DownloadResponseMapper());
    webTestClient =
        WebTestClient.bindToController(controller)
            .controllerAdvice(new GlobalExceptionHandler())
            .build();
  }

  /** Verifies that an unsupported target format is rejected with 400 and INVALID_FORMAT. */
  @Test
  void convertAudio_whenFormatIsUnsupported_returns400() {
    postConvert("/audio/convert?format=xyz", "audio.mp3")
        .expectStatus()
        .isBadRequest()
        .expectBody()
        .jsonPath("$.errorCode")
        .isEqualTo("INVALID_FORMAT");
  }

  /** Verifies that a failed conversion is reported as 422 and CONVERSION_FAILED. */
  @Test
  void convertAudio_whenConversionFails_returns422() {
    whenEncodingFailsWithConversionError();

    postConvert("/audio/convert?format=wav", "audio.mp3")
        .expectStatus()
        .isEqualTo(422)
        .expectBody()
        .jsonPath("$.errorCode")
        .isEqualTo("CONVERSION_FAILED");
  }

  /**
   * Verifies that a successful conversion returns 200 with the converted file name in the download
   * header.
   */
  @Test
  void convertAudio_whenSuccessful_returns200WithFile() {
    whenEncodingWritesOutput("fake audio content", Flux.just(0.0, 50.0, 100.0));

    postConvert("/audio/convert?format=wav", "audio.mp3")
        .expectStatus()
        .isOk()
        .expectHeader()
        .valueMatches("Content-Disposition", ".*audio\\.wav.*");
  }

  /** Verifies that the target format is accepted regardless of its case. */
  @Test
  void convertAudio_whenFormatIsCaseInsensitive_accepts() {
    whenEncodingWritesOutput("content", Flux.just(100.0));

    postConvert("/audio/convert?format=MP3", "audio.mp3").expectStatus().isOk();
  }

  /** Verifies that an unexpected encoder error is reported as 500 and INTERNAL_ERROR. */
  @Test
  void convertAudio_whenEncoderThrowsUnexpectedException_returns500() {
    when(audioEncoder.encode(any(Path.class), any(Path.class), any(AudioFormat.class)))
        .thenReturn(Flux.error(new RuntimeException("Unexpected encoder error")));

    postConvert("/audio/convert?format=mp3", "audio.mp3")
        .expectStatus()
        .is5xxServerError()
        .expectBody()
        .jsonPath("$.errorCode")
        .isEqualTo("INTERNAL_ERROR");
  }

  /** Verifies that the encoder receives the paths and format built from the uploaded file name. */
  @Test
  void convertAudio_verifyEncoderCalledWithCorrectArguments() {
    whenEncodingWritesOutput("content", Flux.just(100.0));

    postConvert("/audio/convert?format=ogg", "song.mp3").expectStatus().isOk();

    verify(audioEncoder)
        .encode(
            argThat(input -> input.getFileName().toString().endsWith("song.mp3")),
            argThat(output -> output.getFileName().toString().equals("song.ogg")),
            argThat(format -> format == AudioFormat.OGG));
  }

  /** Verifies that the streaming endpoint also rejects an unsupported format with 400. */
  @Test
  void convertAudioStream_whenFormatIsUnsupported_returns400() {
    postConvert("/audio/convert/stream?format=xyz", "audio.mp3").expectStatus().isBadRequest();
  }

  /** Verifies that the streaming endpoint answers with an event stream and calls the encoder. */
  @Test
  void convertAudioStream_emitsProgressAndCompleteEvents() {
    when(audioEncoder.encode(any(Path.class), any(Path.class), any(AudioFormat.class)))
        .thenReturn(Flux.just(0.0, 25.0, 50.0, 75.0, 100.0));

    String sse =
        postConvert("/audio/convert/stream?format=wav", "audio.mp3")
            .expectStatus()
            .isOk()
            .expectHeader()
            .contentTypeCompatibleWith(MediaType.TEXT_EVENT_STREAM)
            .expectBody(String.class)
            .returnResult()
            .getResponseBody();

    assertThat(sse).contains("event:progress", "\"progress\":25.0", "event:complete");
    assertThat(sse).contains("\"filename\":\"audio.wav\"");
  }

  /** Verifies that a conversion failure in the streaming endpoint is reported as 422. */
  @Test
  void convertAudioStream_whenConversionFails_returns422() {
    whenEncodingFailsWithConversionError();

    postConvert("/audio/convert/stream?format=wav", "audio.mp3").expectStatus().isEqualTo(422);
  }

  /** Verifies that the temporary files are deleted once the download response has been sent. */
  @Test
  void convertAudio_whenSuccessful_deletesTempFilesAfterResponse() throws Exception {
    whenEncodingWritesOutput("fake audio content", Flux.just(100.0));

    postConvert("/audio/convert?format=wav", "audio.mp3")
        .expectStatus()
        .isOk()
        .expectBody(String.class)
        .isEqualTo("fake audio content");

    awaitNoTempFiles();
  }

  /** Verifies that the temporary files are deleted when the conversion fails. */
  @Test
  void convertAudio_whenConversionFails_deletesTempFiles() throws Exception {
    whenEncodingFailsWithConversionError();

    postConvert("/audio/convert?format=wav", "audio.mp3").expectStatus().isEqualTo(422);

    awaitNoTempFiles();
  }

  /** Verifies that converting to the same format writes to a different file than the input. */
  @Test
  void convertAudio_whenSourceAndTargetFormatMatch_doesNotOverwriteInput() throws Exception {
    whenEncodingWritesOutput("converted", Flux.just(100.0));

    postConvert("/audio/convert?format=mp3", "song.mp3")
        .expectStatus()
        .isOk()
        .expectHeader()
        .valueMatches("Content-Disposition", ".*\"song\\.mp3\".*")
        .expectBody(String.class)
        .isEqualTo("converted");

    verify(audioEncoder)
        .encode(
            argThat(input -> input.getFileName().toString().equals("input-song.mp3")),
            argThat(output -> output.getFileName().toString().equals("song.mp3")),
            argThat(format -> format == AudioFormat.MP3));
    awaitNoTempFiles();
  }

  /**
   * Verifies that only the output is kept until it is downloaded with its single-use token, and
   * that it is deleted afterwards.
   */
  @Test
  void convertAudioStream_keepsOnlyOutputUntilDownload_thenDeletesIt() throws Exception {
    whenEncodingWritesOutput("converted audio", Flux.just(50.0, 100.0));

    String sse =
        postConvert("/audio/convert/stream?format=wav", "audio.mp3")
            .expectStatus()
            .isOk()
            .expectBody(String.class)
            .returnResult()
            .getResponseBody();

    assertThat(sse).contains("event:complete");
    Matcher tokenMatcher = DOWNLOAD_TOKEN_PATTERN.matcher(sse);
    assertThat(tokenMatcher.find()).isTrue();
    String token = tokenMatcher.group(1);

    assertThat(listTempFiles())
        .extracting(path -> path.getFileName().toString())
        .containsExactly("audio.wav");

    webTestClient
        .get()
        .uri("/audio/download/{token}", token)
        .exchange()
        .expectStatus()
        .isOk()
        .expectHeader()
        .valueMatches("Content-Disposition", ".*\"audio\\.wav\".*")
        .expectBody(String.class)
        .isEqualTo("converted audio");

    awaitNoTempFiles();

    webTestClient
        .get()
        .uri("/audio/download/{token}", token)
        .exchange()
        .expectStatus()
        .is5xxServerError()
        .expectBody()
        .jsonPath("$.errorCode")
        .isEqualTo("FILE_PROCESSING_ERROR");
  }

  /** Verifies that the streaming endpoint deletes the temporary files when the conversion fails. */
  @Test
  void convertAudioStream_whenConversionFails_deletesTempFiles() throws Exception {
    whenEncodingFailsWithConversionError();

    postConvert("/audio/convert/stream?format=wav", "audio.mp3").expectStatus().isEqualTo(422);

    awaitNoTempFiles();
  }

  /** Makes the encoder write the given content to the output file and emit the given progress. */
  private void whenEncodingWritesOutput(String content, Flux<Double> progress) {
    when(audioEncoder.encode(any(Path.class), any(Path.class), any(AudioFormat.class)))
        .thenAnswer(
            invocation -> {
              Files.writeString(invocation.getArgument(1, Path.class), content);
              return progress;
            });
  }

  /** Makes the encoder fail with CONVERSION_FAILED. */
  private void whenEncodingFailsWithConversionError() {
    when(audioEncoder.encode(any(Path.class), any(Path.class), any(AudioFormat.class)))
        .thenReturn(
            Flux.error(
                new AudioConversionException(ErrorCode.CONVERSION_FAILED, "Conversion failed")));
  }

  /**
   * Sends a multipart request with a fake audio file.
   *
   * @param uri the endpoint, with its query string
   * @param filename the name of the uploaded file
   * @return the response specification
   */
  private WebTestClient.ResponseSpec postConvert(String uri, String filename) {
    return webTestClient
        .post()
        .uri(uri)
        .contentType(MediaType.MULTIPART_FORM_DATA)
        .body(BodyInserters.fromMultipartData(multipartBody(filename).build()))
        .exchange();
  }

  /**
   * Lists the regular files left under the temporary base directory.
   *
   * @return the files found
   */
  private List<Path> listTempFiles() throws IOException {
    try (Stream<Path> paths = Files.walk(baseDir)) {
      return paths.filter(Files::isRegularFile).toList();
    }
  }

  /**
   * Waits until the asynchronous deletion (boundedElastic) leaves the base directory empty, then
   * asserts it, without using {@code Thread.sleep}.
   */
  private void awaitNoTempFiles() throws Exception {
    await()
        .atMost(Duration.ofSeconds(2))
        .until(
            () -> {
              try (Stream<Path> paths = Files.list(baseDir)) {
                return paths.findAny().isEmpty();
              }
            });
    try (Stream<Path> paths = Files.walk(baseDir)) {
      assertThat(paths.filter(path -> !path.equals(baseDir)).toList()).isEmpty();
    }
  }

  /**
   * Builds a multipart body with a fake audio file.
   *
   * @param filename the name of the uploaded file
   * @return the multipart builder
   */
  private MultipartBodyBuilder multipartBody(String filename) {
    MultipartBodyBuilder builder = new MultipartBodyBuilder();
    builder
        .part(
            "file",
            new ByteArrayResource("fake audio bytes".getBytes()),
            MediaType.APPLICATION_OCTET_STREAM)
        .filename(filename);
    return builder;
  }
}
