package com.juniverse.audioconverter.application.service;

import com.juniverse.audioconverter.application.port.in.ConvertAudioUseCase;
import com.juniverse.audioconverter.application.port.out.AudioConversionGateway;
import com.juniverse.audioconverter.domain.exception.ConversionException;
import com.juniverse.audioconverter.domain.exception.ErrorCodes;
import com.juniverse.audioconverter.domain.model.AudioFormat;
import com.juniverse.audioconverter.domain.model.AudioSource;
import com.juniverse.audioconverter.domain.model.ConversionEvent;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

/**
 * Validates a conversion request and delegates it to the remote service.
 *
 * @author ajuarez
 */
@Service
public class ConvertAudioService implements ConvertAudioUseCase {
  /** Remote service that performs the conversion. */
  private final AudioConversionGateway conversionGateway;

  /**
   * Creates the service.
   *
   * @param conversionGateway the remote conversion service
   */
  public ConvertAudioService(AudioConversionGateway conversionGateway) {
    this.conversionGateway = conversionGateway;
  }

  /**
   * {@inheritDoc}
   *
   * <p>Rejects requests whose target format equals the format of the file.
   */
  @Override
  public Flux<ConversionEvent> convert(AudioSource source, AudioFormat targetFormat) {
    boolean sameFormat =
        AudioFormat.fromFileName(source.fileName()).map(targetFormat::equals).orElse(false);
    if (sameFormat) {
      return Flux.error(
          new ConversionException(
              ErrorCodes.SAME_FORMAT,
              "The file is already in " + targetFormat.getLabel() + " format"));
    }
    return conversionGateway.convert(source, targetFormat);
  }
}
