package com.juniverse.converter.infrastructure.encoding;

import com.juniverse.converter.application.port.out.AudioEncoder;
import com.juniverse.converter.domain.exception.AudioConversionException;
import com.juniverse.converter.domain.exception.ErrorCode;
import com.juniverse.converter.domain.model.AudioFormat;
import java.io.File;
import java.nio.file.Path;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.FluxSink;
import reactor.core.scheduler.Schedulers;
import ws.schild.jave.Encoder;
import ws.schild.jave.EncoderException;
import ws.schild.jave.MultimediaObject;
import ws.schild.jave.encode.AudioAttributes;
import ws.schild.jave.encode.EncodingAttributes;
import ws.schild.jave.info.MultimediaInfo;

/**
 * {@link AudioEncoder} backed by JAVE (an embedded FFmpeg).
 *
 * @author ajuarez
 */
@Component
@Slf4j
public class JaveAudioEncoder implements AudioEncoder {

  /**
   * Encodes the input file on the {@code boundedElastic} scheduler and emits the progress
   * percentages. Cancelling the subscription aborts the encoder.
   *
   * @param input the source file
   * @param output the file to write
   * @param format the target format
   * @return the progress stream; it fails with an {@link AudioConversionException} if the
   *     conversion fails
   */
  @Override
  public Flux<Double> encode(Path input, Path output, AudioFormat format) {
    File inputFile = input.toFile();
    File outputFile = output.toFile();

    return Flux.<Double>create(sink -> encodeInto(sink, inputFile, outputFile, format))
        .subscribeOn(Schedulers.boundedElastic(), false);
  }

  /** Runs the blocking encoding and reports its result through the sink. */
  private void encodeInto(
      FluxSink<Double> sink, File inputFile, File outputFile, AudioFormat format) {
    if (!isRegularFile(inputFile)) {
      sink.error(
          new AudioConversionException(
              ErrorCode.CONVERSION_FAILED, "Invalid input file: " + inputFile.getName()));
      return;
    }
    try {
      Encoder encoder = new Encoder();
      sink.onCancel(encoder::abortEncoding);
      MultimediaObject inputObject = new MultimediaObject(inputFile);
      long duration = readDuration(inputObject);
      EncodingAttributes encodingAttributes = createEncodingAttributes(format);

      log.debug("Starting audio conversion...");
      log.info("Input: {}", inputFile);
      log.info("Output: {}", outputFile);
      log.info("Format: {}", format);

      long startTime = System.currentTimeMillis();
      encoder.encode(
          inputObject,
          outputFile,
          encodingAttributes,
          new EncodingProgressListener(duration, sink));
      long endTime = System.currentTimeMillis();

      logSummary(inputFile, outputFile, endTime - startTime);
      sink.complete();
    } catch (EncoderException e) {
      if (sink.isCancelled()) {
        log.info("Conversion cancelled by the client: {}", inputFile.getName());
        return;
      }
      log.error("Error during the conversion: {}", e.getMessage());
      sink.error(new AudioConversionException(ErrorCode.CONVERSION_FAILED, e.getMessage(), e));
    } catch (IllegalArgumentException e) {
      log.error("Unexpected error: {}", e.getMessage());
      sink.error(new AudioConversionException(ErrorCode.FILE_PROCESSING_ERROR, e.getMessage(), e));
    }
  }

  /** Checks that the input exists and is a regular file. */
  private boolean isRegularFile(File inputFile) {
    if (!inputFile.exists()) {
      log.error("Error: the input file '{}' does not exist.", inputFile.getName());
      return false;
    }
    if (!inputFile.isFile()) {
      log.error("Error: '{}' is not a valid file.", inputFile.getName());
      return false;
    }
    return true;
  }

  /**
   * Reads the duration of the source file.
   *
   * @return the duration in milliseconds, or 0 if it cannot be read
   */
  private long readDuration(MultimediaObject inputObject) {
    try {
      MultimediaInfo inputInfo = inputObject.getInfo();
      return inputInfo.getDuration();
    } catch (EncoderException e) {
      log.info("Could not read the file duration, continuing...");
      return 0;
    }
  }

  /**
   * Builds the encoding attributes for the target format.
   *
   * @param format the target format
   * @return the output format and the audio attributes
   */
  private EncodingAttributes createEncodingAttributes(AudioFormat format) {
    AudioAttributes audioAttributes = AudioAttributesFactory.create(format);
    EncodingAttributes encodingAttributes = new EncodingAttributes();
    encodingAttributes.setOutputFormat(format.extension());
    encodingAttributes.setAudioAttributes(audioAttributes);
    return encodingAttributes;
  }

  /** Logs the elapsed time and the size change of the conversion. */
  private void logSummary(File inputFile, File outputFile, long elapsedMillis) {
    log.debug("Conversion completed successfully");
    log.debug("Elapsed time: {}", MediaLogFormatter.formatTime(elapsedMillis));
    log.debug("Original file: {}", MediaLogFormatter.formatFileSize(inputFile.length()));
    log.debug("Converted file: {}", MediaLogFormatter.formatFileSize(outputFile.length()));
    if (inputFile.length() > 0) {
      log.debug(
          MediaLogFormatter.describeSizeChange((double) outputFile.length() / inputFile.length()));
    }
  }
}
