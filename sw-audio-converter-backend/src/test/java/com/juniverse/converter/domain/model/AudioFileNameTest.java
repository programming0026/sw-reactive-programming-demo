package com.juniverse.converter.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * @author ajuarez
 */
class AudioFileNameTest {

  /** Verifies that file names lose their path segments and unsafe characters. */
  @Test
  void of_removesPathsAndUnsafeCharacters() {
    assertThat(AudioFileName.of("../../etc/passwd").value()).isEqualTo("passwd");
    assertThat(AudioFileName.of("..\\..\\windows\\song.mp3").value()).isEqualTo("song.mp3");
    assertThat(AudioFileName.of("my \"song\".mp3").value()).isEqualTo("my _song_.mp3");
    assertThat(AudioFileName.of("..").value()).isEqualTo("audio");
    assertThat(AudioFileName.of(".mp3").value()).isEqualTo("audio.mp3");
    assertThat(AudioFileName.of("").value()).isEqualTo("audio");
    assertThat(AudioFileName.of(null).value()).isEqualTo("audio");
  }

  /** Verifies that the extension is replaced by the one of the target format. */
  @Test
  void withExtension_replacesTheExtension() {
    assertThat(AudioFileName.of("song.mp3").withExtension(AudioFormat.WAV)).isEqualTo("song.wav");
    assertThat(AudioFileName.of("my.song.mp3").withExtension(AudioFormat.OGG))
        .isEqualTo("my.song.ogg");
    assertThat(AudioFileName.of("song").withExtension(AudioFormat.FLAC)).isEqualTo("song.flac");
  }
}
