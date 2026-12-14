package com.juniverse.converter.presentation.web.mapper;

import com.juniverse.converter.application.model.ConvertedAudio;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

/**
 * Maps a converted file to its download response.
 *
 * @author ajuarez
 */
@Component
public class DownloadResponseMapper {

  /**
   * Builds a {@code 200} attachment response with the file name, content type and length.
   *
   * @param audio the converted file
   * @return the response that streams the file
   */
  public ResponseEntity<Flux<DataBuffer>> toResponse(ConvertedAudio audio) {
    return ResponseEntity.ok()
        .header(
            HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + audio.filename() + "\"")
        .contentType(MediaType.APPLICATION_OCTET_STREAM)
        .contentLength(audio.sizeBytes())
        .body(audio.content());
  }
}
