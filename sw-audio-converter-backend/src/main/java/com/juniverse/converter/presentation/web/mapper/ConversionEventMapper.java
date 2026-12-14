package com.juniverse.converter.presentation.web.mapper;

import com.juniverse.converter.domain.model.ConversionCompleted;
import com.juniverse.converter.domain.model.ConversionEvent;
import com.juniverse.converter.domain.model.ConversionProgress;
import java.util.Map;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.stereotype.Component;

/**
 * Maps the conversion events to the Server-Sent Events sent to the client.
 *
 * @author ajuarez
 */
@Component
public class ConversionEventMapper {
  private static final String PROGRESS_EVENT = "progress";
  private static final String COMPLETE_EVENT = "complete";

  /**
   * Maps a conversion event.
   *
   * @param event the event to send
   * @return a {@code progress} event with {@code {progress}} or a {@code complete} event with
   *     {@code {filename, downloadToken}}
   */
  public ServerSentEvent<Map<String, Object>> toServerSentEvent(ConversionEvent event) {
    return switch (event) {
      case ConversionProgress(double percentage) ->
          build(PROGRESS_EVENT, Map.of("progress", percentage));
      case ConversionCompleted(String filename, String downloadToken) ->
          build(COMPLETE_EVENT, Map.of("filename", filename, "downloadToken", downloadToken));
    };
  }

  /**
   * Builds a named Server-Sent Event.
   *
   * @param eventName the event name
   * @param data the event payload
   * @return the event
   */
  private ServerSentEvent<Map<String, Object>> build(String eventName, Map<String, Object> data) {
    return ServerSentEvent.<Map<String, Object>>builder().event(eventName).data(data).build();
  }
}
