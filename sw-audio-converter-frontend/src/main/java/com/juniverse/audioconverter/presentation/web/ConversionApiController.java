package com.juniverse.audioconverter.presentation.web;

import com.juniverse.audioconverter.application.port.in.ConvertAudioUseCase;
import com.juniverse.audioconverter.application.port.in.DownloadConvertedAudioUseCase;
import com.juniverse.audioconverter.domain.exception.ConversionException;
import com.juniverse.audioconverter.domain.exception.ErrorCodes;
import com.juniverse.audioconverter.domain.model.AudioFormat;
import com.juniverse.audioconverter.domain.model.AudioSource;
import java.nio.charset.StandardCharsets;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Endpoints used by the page: convert with live progress and download the result.
 *
 * @author ajuarez
 */
@RestController
@RequestMapping("/api")
public class ConversionApiController {
  /** Converts the uploaded files. */
  private final ConvertAudioUseCase convertAudioUseCase;

  /** Opens the converted files. */
  private final DownloadConvertedAudioUseCase downloadUseCase;

  /** Builds the events sent to the browser. */
  private final ConversionEventMapper eventMapper;

  /**
   * Creates the controller.
   *
   * @param convertAudioUseCase the use case that converts audio
   * @param downloadUseCase the use case that opens converted files
   * @param eventMapper the mapper of conversion events
   */
  public ConversionApiController(
      ConvertAudioUseCase convertAudioUseCase,
      DownloadConvertedAudioUseCase downloadUseCase,
      ConversionEventMapper eventMapper) {
    this.convertAudioUseCase = convertAudioUseCase;
    this.downloadUseCase = downloadUseCase;
    this.eventMapper = eventMapper;
  }

  /**
   * Converts the uploaded file and reports the progress as server-sent events: {@code progress}
   * while encoding, then {@code complete} with the download token, or {@code error}. If the client
   * disconnects the conversion is aborted.
   *
   * @param file the audio file to convert
   * @param format the output format, such as {@code mp3}
   * @return the stream of events
   */
  @PostMapping(
      path = "/convert",
      consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
      produces = MediaType.TEXT_EVENT_STREAM_VALUE)
  public Flux<ServerSentEvent<Object>> convert(
      @RequestPart("file") FilePart file, @RequestParam("format") String format) {
    AudioFormat targetFormat =
        AudioFormat.fromExtension(format)
            .orElseThrow(
                () ->
                    new ConversionException(
                        ErrorCodes.INVALID_FORMAT, "Unsupported output format: " + format));
    AudioSource source = new AudioSource(FileNames.sanitize(file.filename()), file.content());

    return convertAudioUseCase
        .convert(source, targetFormat)
        .map(eventMapper::toServerSentEvent)
        .onErrorResume(
            ConversionException.class, error -> Flux.just(eventMapper.toServerSentEvent(error)));
  }

  /**
   * Streams a converted file to the browser. The token can only be used once.
   *
   * @param token the download token received in the {@code complete} event
   * @param filename the name to give to the downloaded file
   * @return the file as an attachment
   */
  @GetMapping("/download/{token}")
  public Mono<ResponseEntity<Flux<DataBuffer>>> download(
      @PathVariable String token, @RequestParam(defaultValue = "audio") String filename) {
    ContentDisposition disposition =
        ContentDisposition.attachment()
            .filename(FileNames.sanitize(filename), StandardCharsets.UTF_8)
            .build();
    return downloadUseCase
        .download(token)
        .map(
            content ->
                ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                    .body(content));
  }
}
