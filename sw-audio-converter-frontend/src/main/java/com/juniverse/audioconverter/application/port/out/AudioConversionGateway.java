package com.juniverse.audioconverter.application.port.out;

import com.juniverse.audioconverter.domain.model.AudioFormat;
import com.juniverse.audioconverter.domain.model.AudioSource;
import com.juniverse.audioconverter.domain.model.ConversionEvent;
import reactor.core.publisher.Flux;

/**
 * Access to the remote service that converts audio.
 *
 * @author ajuarez
 */
public interface AudioConversionGateway {

  /**
   * Sends a file to the remote service and relays its events.
   *
   * @param source the file to convert
   * @param targetFormat the desired format
   * @return progress events followed by one result event
   */
  Flux<ConversionEvent> convert(AudioSource source, AudioFormat targetFormat);
}
