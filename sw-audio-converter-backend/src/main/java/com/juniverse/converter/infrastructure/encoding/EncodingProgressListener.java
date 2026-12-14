package com.juniverse.converter.infrastructure.encoding;

import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;
import reactor.core.publisher.FluxSink;
import ws.schild.jave.info.MultimediaInfo;
import ws.schild.jave.progress.EncoderProgressListener;

/**
 * Turns the callbacks of the JAVE encoder into progress percentages published to a sink.
 *
 * @author ajuarez
 */
@Slf4j
class EncodingProgressListener implements EncoderProgressListener {

  private static final long UPDATE_INTERVAL = 500;

  private final FluxSink<Double> sink;
  private long totalDuration;
  private long lastUpdateTime = 0;

  /**
   * Creates a listener that publishes the progress to the given sink.
   *
   * @param totalDuration the duration of the source in milliseconds, or 0 if unknown
   * @param sink the sink that receives the percentages
   */
  EncodingProgressListener(long totalDuration, FluxSink<Double> sink) {
    this.totalDuration = totalDuration;
    this.sink = sink;
  }

  /** Logs the source file information and keeps its duration to compute the progress. */
  @Override
  public void sourceInfo(MultimediaInfo info) {
    if (info.getDuration() > 0) {
      this.totalDuration = info.getDuration();
    }
    log.debug("File information:");
    log.debug("Duration: {}", MediaLogFormatter.formatDuration(info.getDuration()));
    if (info.getAudio() != null) {
      log.debug("Bitrate: {} bps", info.getAudio().getBitRate());
      log.debug("Channels: {}", info.getAudio().getChannels());
      log.debug("Sampling Rate: {} Hz", info.getAudio().getSamplingRate());
    }
  }

  /**
   * Publishes the progress as a percentage, at most once every 500 ms (the 100% update is always
   * sent).
   *
   * @param permil the progress in thousandths (0-1000)
   */
  @Override
  public void progress(int permil) {
    long currentTime = System.currentTimeMillis();
    if (currentTime - lastUpdateTime >= UPDATE_INTERVAL || permil >= 1000) {
      lastUpdateTime = currentTime;

      double percentage = permil / 10.0;
      long processedDuration = (totalDuration * permil) / 1000;
      log.info(
          "Progress: {}{}({}/{})",
          MediaLogFormatter.createProgressBar(percentage),
          String.format(" %.1f%% ", percentage),
          MediaLogFormatter.formatDuration(processedDuration),
          MediaLogFormatter.formatDuration(totalDuration));

      sink.next(percentage);
    }
  }

  /** Logs the informative messages emitted by the encoder. */
  @Override
  public void message(String message) {
    if (StringUtils.hasText(message)) {
      log.info("Info: {}", message);
    }
  }
}
