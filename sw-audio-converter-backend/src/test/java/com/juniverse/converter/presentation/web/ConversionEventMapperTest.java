package com.juniverse.converter.presentation.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.juniverse.converter.domain.model.ConversionCompleted;
import com.juniverse.converter.domain.model.ConversionProgress;
import com.juniverse.converter.presentation.web.mapper.ConversionEventMapper;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * @author ajuarez
 */
class ConversionEventMapperTest {

  private final ConversionEventMapper mapper = new ConversionEventMapper();

  /** Verifies that the progress is sent as a {@code progress} event. */
  @Test
  void toServerSentEvent_mapsProgress() {
    var event = mapper.toServerSentEvent(new ConversionProgress(42.5));
    assertThat(event.event()).isEqualTo("progress");
    assertThat(event.data()).isEqualTo(Map.of("progress", 42.5));
  }

  /** Verifies that the completion is sent as a {@code complete} event with the token. */
  @Test
  void toServerSentEvent_mapsCompletion() {
    var event = mapper.toServerSentEvent(new ConversionCompleted("audio.wav", "token-1"));
    assertThat(event.event()).isEqualTo("complete");
    assertThat(event.data()).isEqualTo(Map.of("filename", "audio.wav", "downloadToken", "token-1"));
  }
}
