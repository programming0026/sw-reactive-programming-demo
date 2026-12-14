package com.juniverse.converter.infrastructure.encoding;

import static org.assertj.core.api.Assertions.assertThat;

import com.juniverse.converter.domain.exception.AudioConversionException;
import com.juniverse.converter.domain.exception.ErrorCode;
import com.juniverse.converter.domain.model.AudioFormat;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import reactor.test.StepVerifier;

/**
 * @author ajuarez
 */
class JaveAudioEncoderTest {

  /** Temporary directory managed by JUnit. */
  @TempDir private Path dir;

  private final JaveAudioEncoder encoder = new JaveAudioEncoder();

  /** Verifies that a missing input file fails with CONVERSION_FAILED. */
  @Test
  void encode_whenInputDoesNotExist_failsWithConversionFailed() {
    StepVerifier.create(
            encoder.encode(dir.resolve("missing.mp3"), dir.resolve("out.wav"), AudioFormat.WAV))
        .expectErrorSatisfies(
            e -> {
              assertThat(e).isInstanceOf(AudioConversionException.class);
              assertThat(((AudioConversionException) e).getErrorCode())
                  .isEqualTo(ErrorCode.CONVERSION_FAILED);
            })
        .verify();
  }

  /** Verifies that a directory is not accepted as an input file. */
  @Test
  void encode_whenInputIsADirectory_failsWithConversionFailed() {
    StepVerifier.create(encoder.encode(dir, dir.resolve("out.wav"), AudioFormat.WAV))
        .expectErrorSatisfies(
            e ->
                assertThat(((AudioConversionException) e).getErrorCode())
                    .isEqualTo(ErrorCode.CONVERSION_FAILED))
        .verify();
  }
}
