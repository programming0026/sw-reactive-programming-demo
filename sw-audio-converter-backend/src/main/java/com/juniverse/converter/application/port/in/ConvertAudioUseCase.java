package com.juniverse.converter.application.port.in;

import com.juniverse.converter.application.model.ConvertedAudio;
import com.juniverse.converter.domain.model.ConversionEvent;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * @author ajuarez
 */
public interface ConvertAudioUseCase {
  /**
   * Converts the upload and returns the result directly.
   *
   * @param upload the audio file to convert
   * @param format the target format (case-insensitive)
   * @return the converted file
   * @throws com.juniverse.converter.domain.exception.AudioConversionException with {@code
   *     INVALID_FORMAT} if the format is not supported
   */
  Mono<ConvertedAudio> convert(AudioUpload upload, String format);

  /**
   * Converts the upload and reports the progress. The last event is a completion with the token to
   * download the result.
   *
   * @param upload the audio file to convert
   * @param format the target format (case-insensitive)
   * @return the progress events followed by the completion event
   * @throws com.juniverse.converter.domain.exception.AudioConversionException with {@code
   *     INVALID_FORMAT} if the format is not supported
   */
  Flux<ConversionEvent> convertWithProgress(AudioUpload upload, String format);
}
