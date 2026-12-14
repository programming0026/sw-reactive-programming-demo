package com.juniverse.audioconverter.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.juniverse.audioconverter.domain.model.AudioFormat;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Tests of {@link AudioFormat}: lookup by extension and by file name.
 *
 * @author ajuarez
 */
class AudioFormatTest {

  /** An extension is matched ignoring case and surrounding spaces. */
  @Test
  void findsAFormatIgnoringCaseAndSpaces() {
    assertEquals(AudioFormat.MP3, AudioFormat.fromExtension(" MP3 ").orElseThrow());
  }

  /**
   * Unknown, blank or null extensions find no format.
   *
   * @param value the extension to look up
   */
  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {"mp4", "txt", " "})
  void rejectsUnsupportedExtensions(String value) {
    assertTrue(AudioFormat.fromExtension(value).isEmpty());
  }

  /** The format comes from the last extension of the file name, ignoring case. */
  @Test
  void detectsTheFormatOfAFileName() {
    assertEquals(AudioFormat.WAV, AudioFormat.fromFileName("cancion.demo.WAV").orElseThrow());
  }

  /**
   * File names without an extension, ending in a dot or with an unknown extension find no format.
   *
   * @param fileName the file name to inspect
   */
  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {"sin-extension", "termina-en-punto.", "nota.txt"})
  void returnsEmptyWhenTheFileNameHasNoKnownFormat(String fileName) {
    assertTrue(AudioFormat.fromFileName(fileName).isEmpty());
  }
}
