package com.juniverse.audioconverter.presentation.web;

import com.juniverse.audioconverter.domain.exception.ConversionException;
import com.juniverse.audioconverter.domain.model.ConversionEvent;
import com.juniverse.audioconverter.domain.model.ConversionProgress;
import com.juniverse.audioconverter.domain.model.ConversionResult;
import com.juniverse.audioconverter.presentation.web.dto.CompleteResponse;
import com.juniverse.audioconverter.presentation.web.dto.ErrorResponse;
import com.juniverse.audioconverter.presentation.web.dto.ProgressResponse;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.stereotype.Component;

/**
 * Turns domain events and errors into the server-sent events that the browser reads.
 *
 * @author ajuarez
 */
@Component
public class ConversionEventMapper {
  /** Name of the event that reports progress. */
  private static final String PROGRESS_EVENT = "progress";

  /** Name of the event that reports the finished conversion. */
  private static final String COMPLETE_EVENT = "complete";

  /** Name of the event that reports a failure. */
  private static final String ERROR_EVENT = "error";

  /**
   * Maps a conversion event.
   *
   * @param event the progress or the result of a conversion
   * @return the event to send to the browser
   */
  public ServerSentEvent<Object> toServerSentEvent(ConversionEvent event) {
    return switch (event) {
      case ConversionProgress(double percentage) ->
          build(PROGRESS_EVENT, new ProgressResponse(percentage));
      case ConversionResult(String fileName, String downloadToken) ->
          build(COMPLETE_EVENT, new CompleteResponse(fileName, downloadToken));
    };
  }

  /**
   * Maps a failure that happened after the stream started, when the HTTP status can no longer
   * change.
   *
   * @param error the failure
   * @return the event to send to the browser
   */
  public ServerSentEvent<Object> toServerSentEvent(ConversionException error) {
    return build(ERROR_EVENT, new ErrorResponse(error.getErrorCode(), error.getMessage()));
  }

  /**
   * Builds a named Server-Sent Event.
   *
   * @param name the event name
   * @param data the event payload
   * @return the event
   */
  private ServerSentEvent<Object> build(String name, Object data) {
    return ServerSentEvent.builder(data).event(name).build();
  }
}
