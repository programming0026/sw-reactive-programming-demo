package com.juniverse.audioconverter.application.port.in;

import com.juniverse.audioconverter.domain.model.AudioFormat;
import com.juniverse.audioconverter.domain.model.AudioSource;
import com.juniverse.audioconverter.domain.model.ConversionEvent;
import reactor.core.publisher.Flux;

/**
 * Converts an audio file and reports its progress.
 *
 * @author ajuarez
 */
public interface ConvertAudioUseCase {

  /**
   * Converts a file. The conversion starts when the result is subscribed to and is aborted when the
   * subscription is cancelled.
   *
   * @param source the file to convert
   * @param targetFormat the desired format
   * @return progress events followed by one result event; it fails with a {@code
   *     ConversionException} when the conversion cannot be completed
   */
  Flux<ConversionEvent> convert(AudioSource source, AudioFormat targetFormat);
}
