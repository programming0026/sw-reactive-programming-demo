package com.juniverse.converter.infrastructure.encoding;

import com.juniverse.converter.domain.model.AudioFormat;
import ws.schild.jave.encode.AudioAttributes;

/**
 * Selects the codec, bit rate, channels and sampling rate of each target format.
 *
 * @author ajuarez
 */
final class AudioAttributesFactory {
  private static final int CHANNELS = 2;
  private static final int SAMPLING_RATE = 44100;
  private static final int LOSSY_BIT_RATE = 128000;

  /** Utility class; not meant to be instantiated. */
  private AudioAttributesFactory() {}

  /**
   * Builds the audio attributes for the target format.
   *
   * @param format the target format
   * @return the audio attributes
   */
  static AudioAttributes create(AudioFormat format) {
    AudioAttributes audioAttributes = new AudioAttributes();
    audioAttributes.setChannels(CHANNELS);
    audioAttributes.setSamplingRate(SAMPLING_RATE);
    switch (format) {
      case MP3 -> lossy(audioAttributes, "libmp3lame");
      case WAV -> lossless(audioAttributes, "pcm_s16le");
      case OGG -> lossy(audioAttributes, "libvorbis");
      case AAC -> lossy(audioAttributes, "aac");
      case FLAC -> lossless(audioAttributes, "flac");
      case WMA -> lossy(audioAttributes, "wmav2");
    }
    return audioAttributes;
  }

  /**
   * Configures a lossy codec with the fixed bit rate.
   *
   * @param audioAttributes the attributes to configure
   * @param codec the FFmpeg codec name
   */
  private static void lossy(AudioAttributes audioAttributes, String codec) {
    audioAttributes.setCodec(codec);
    audioAttributes.setBitRate(LOSSY_BIT_RATE);
  }

  /**
   * Configures a lossless codec, which has no bit rate.
   *
   * @param audioAttributes the attributes to configure
   * @param codec the FFmpeg codec name
   */
  private static void lossless(AudioAttributes audioAttributes, String codec) {
    audioAttributes.setCodec(codec);
    audioAttributes.setBitRate(null);
  }
}
