package com.juniverse.audioconverter.application;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.juniverse.audioconverter.application.port.out.AudioConversionGateway;
import com.juniverse.audioconverter.application.service.ConvertAudioService;
import com.juniverse.audioconverter.domain.exception.ConversionException;
import com.juniverse.audioconverter.domain.exception.ErrorCodes;
import com.juniverse.audioconverter.domain.model.AudioFormat;
import com.juniverse.audioconverter.domain.model.AudioSource;
import com.juniverse.audioconverter.domain.model.ConversionProgress;
import com.juniverse.audioconverter.domain.model.ConversionResult;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

/**
 * Tests of {@link ConvertAudioService}: validation and delegation to the gateway.
 *
 * @author ajuarez
 */
class ConvertAudioServiceTest {
  /** Mocked remote conversion service. */
  private final AudioConversionGateway gateway = mock(AudioConversionGateway.class);

  /** Service under test. */
  private final ConvertAudioService service = new ConvertAudioService(gateway);

  /** When the formats differ, the events of the gateway are returned unchanged. */
  @Test
  void delegatesToTheGatewayWhenTheFormatsDiffer() {
    AudioSource source = new AudioSource("song.wav", Flux.empty());
    when(gateway.convert(any(), any()))
        .thenReturn(Flux.just(new ConversionProgress(50), new ConversionResult("song.mp3", "t")));

    StepVerifier.create(service.convert(source, AudioFormat.MP3))
        .expectNext(new ConversionProgress(50))
        .expectNext(new ConversionResult("song.mp3", "t"))
        .verifyComplete();
    verify(gateway).convert(source, AudioFormat.MP3);
  }

  /**
   * When the file already has the target format the request fails with {@code SAME_FORMAT} and the
   * gateway is never called.
   */
  @Test
  void failsWhenTheFileIsAlreadyInTheTargetFormat() {
    AudioSource source = new AudioSource("song.MP3", Flux.empty());

    StepVerifier.create(service.convert(source, AudioFormat.MP3))
        .expectErrorMatches(
            error ->
                error instanceof ConversionException conversion
                    && conversion.getErrorCode().equals(ErrorCodes.SAME_FORMAT))
        .verify();
    verifyNoInteractions(gateway);
  }
}
