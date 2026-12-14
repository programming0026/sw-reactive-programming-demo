package com.juniverse.converter.presentation.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.juniverse.converter.application.model.ConvertedAudio;
import com.juniverse.converter.presentation.web.mapper.DownloadResponseMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import reactor.core.publisher.Flux;

/**
 * @author ajuarez
 */
class DownloadResponseMapperTest {

  private final DownloadResponseMapper mapper = new DownloadResponseMapper();

  /** Verifies the attachment name, content type and content length of the response. */
  @Test
  void toResponse_setsDownloadHeaders() {
    var response = mapper.toResponse(new ConvertedAudio("song.wav", 5, Flux.empty()));
    assertThat(response.getStatusCode().value()).isEqualTo(200);
    assertThat(response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION))
        .isEqualTo("attachment; filename=\"song.wav\"");
    assertThat(response.getHeaders().getContentType())
        .isEqualTo(MediaType.APPLICATION_OCTET_STREAM);
    assertThat(response.getHeaders().getContentLength()).isEqualTo(5);
  }
}
