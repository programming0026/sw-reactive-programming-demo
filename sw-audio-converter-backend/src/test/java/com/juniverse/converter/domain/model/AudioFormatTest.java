package com.juniverse.converter.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.juniverse.converter.domain.exception.AudioConversionException;
import com.juniverse.converter.domain.exception.ErrorCode;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * @author ajuarez
 */
class AudioFormatTest {

  /**
   * Verifies that every supported format is accepted, ignoring case and surrounding spaces.
   *
   * @param value the format under test
   */
  @ParameterizedTest
  @ValueSource(strings = {"mp3", "WAV", " ogg ", "aac", "Flac", "wma"})
  void from_acceptsSupportedFormats(String value) {
    assertThat(AudioFormat.from(value).extension()).isEqualTo(value.trim().toLowerCase());
  }

  /**
   * Verifies that an unsupported format fails with INVALID_FORMAT and lists the valid formats.
   *
   * @param value the format under test
   */
  @ParameterizedTest
  @NullSource
  @ValueSource(strings = {"xyz", "", "mp4"})
  void from_rejectsUnsupportedFormats(String value) {
    assertThatThrownBy(() -> AudioFormat.from(value))
        .isInstanceOfSatisfying(
            AudioConversionException.class,
            e -> {
              assertThat(e.getErrorCode()).isEqualTo(ErrorCode.INVALID_FORMAT);
              assertThat(e.getMessage())
                  .startsWith("Unsupported format: '" + (value == null ? "" : value) + "'")
                  .contains("mp3", "wav", "ogg", "aac", "flac", "wma");
            });
  }
}
