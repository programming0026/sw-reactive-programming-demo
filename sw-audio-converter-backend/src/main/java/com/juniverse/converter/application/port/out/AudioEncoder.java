package com.juniverse.converter.application.port.out;

import com.juniverse.converter.domain.model.AudioFormat;
import java.nio.file.Path;
import reactor.core.publisher.Flux;

/**
 * @author ajuarez
 */
public interface AudioEncoder {
  /**
   * Converts an audio file and reports the encoding progress. Cancelling the subscription aborts
   * the encoding.
   *
   * @param input the source file
   * @param output the file to write
   * @param format the target format
   * @return a stream of progress percentages (0-100) that completes when the conversion ends
   */
  Flux<Double> encode(Path input, Path output, AudioFormat format);
}
