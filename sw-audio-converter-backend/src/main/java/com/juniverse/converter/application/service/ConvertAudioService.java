package com.juniverse.converter.application.service;

import com.juniverse.converter.application.model.ConvertedAudio;
import com.juniverse.converter.application.port.in.AudioUpload;
import com.juniverse.converter.application.port.in.ConvertAudioUseCase;
import com.juniverse.converter.application.port.out.AudioEncoder;
import com.juniverse.converter.application.port.out.DownloadTokenStore;
import com.juniverse.converter.application.port.out.FileContentReader;
import com.juniverse.converter.application.port.out.TempDirectoryGateway;
import com.juniverse.converter.domain.exception.AudioConversionException;
import com.juniverse.converter.domain.exception.ErrorCode;
import com.juniverse.converter.domain.model.AudioFileName;
import com.juniverse.converter.domain.model.AudioFormat;
import com.juniverse.converter.domain.model.ConversionCompleted;
import com.juniverse.converter.domain.model.ConversionEvent;
import com.juniverse.converter.domain.model.ConversionProgress;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Orchestrates the conversion: saves the upload in a private temporary directory, encodes it and
 * cleans the temporary files when the flow fails or is cancelled.
 *
 * @author ajuarez
 */
@Service
@RequiredArgsConstructor
public class ConvertAudioService implements ConvertAudioUseCase {
  private static final String INPUT_PREFIX = "input-";

  private final AudioEncoder audioEncoder;
  private final TempDirectoryGateway tempDirectoryGateway;
  private final FileContentReader fileContentReader;
  private final DownloadTokenStore downloadTokenStore;

  /** {@inheritDoc} */
  @Override
  public Mono<ConvertedAudio> convert(AudioUpload upload, String format) {
    AudioFormat targetFormat = AudioFormat.from(format);
    AudioFileName fileName = AudioFileName.of(upload.filename());

    return tempDirectoryGateway
        .create()
        .flatMap(
            tempDir -> {
              Path inputPath = tempDir.resolve(INPUT_PREFIX + fileName.value());
              Path outputPath = tempDir.resolve(fileName.withExtension(targetFormat));

              return encode(upload, fileName, inputPath, outputPath, targetFormat)
                  .then(Mono.fromCallable(() -> toConvertedAudio(inputPath, outputPath, tempDir)))
                  .doOnError(e -> tempDirectoryGateway.deleteAsync(tempDir))
                  .doOnCancel(() -> tempDirectoryGateway.deleteAsync(tempDir));
            });
  }

  /** {@inheritDoc} */
  @Override
  public Flux<ConversionEvent> convertWithProgress(AudioUpload upload, String format) {
    AudioFormat targetFormat = AudioFormat.from(format);
    AudioFileName fileName = AudioFileName.of(upload.filename());

    return tempDirectoryGateway
        .create()
        .flatMapMany(
            tempDir -> {
              Path inputPath = tempDir.resolve(INPUT_PREFIX + fileName.value());
              Path outputPath = tempDir.resolve(fileName.withExtension(targetFormat));

              return encode(upload, fileName, inputPath, outputPath, targetFormat)
                  .<ConversionEvent>map(ConversionProgress::new)
                  .concatWith(
                      Mono.fromCallable(
                          () -> toCompletedEvent(inputPath, outputPath, fileName, targetFormat)))
                  .doOnError(e -> tempDirectoryGateway.deleteAsync(tempDir))
                  .doOnCancel(() -> tempDirectoryGateway.deleteAsync(tempDir));
            });
  }

  /**
   * Saves the upload and encodes it.
   *
   * @return the progress percentages
   */
  private Flux<Double> encode(
      AudioUpload upload,
      AudioFileName fileName,
      Path inputPath,
      Path outputPath,
      AudioFormat targetFormat) {
    return upload
        .transferTo(inputPath)
        .onErrorMap(
            e ->
                new AudioConversionException(
                    ErrorCode.FILE_PROCESSING_ERROR,
                    "Error processing the input file: " + fileName.value(),
                    e))
        .thenMany(audioEncoder.encode(inputPath, outputPath, targetFormat));
  }

  /** Deletes the input and exposes the output as a stream that removes the directory when done. */
  private ConvertedAudio toConvertedAudio(Path inputPath, Path outputPath, Path tempDir)
      throws IOException {
    tempDirectoryGateway.delete(inputPath);
    return new ConvertedAudio(
        outputPath.getFileName().toString(),
        Files.size(outputPath),
        fileContentReader.readAndDelete(outputPath, tempDir));
  }

  /** Deletes the input and registers the output to be downloaded once. */
  private ConversionCompleted toCompletedEvent(
      Path inputPath, Path outputPath, AudioFileName fileName, AudioFormat targetFormat) {
    tempDirectoryGateway.delete(inputPath);
    String token = downloadTokenStore.register(outputPath);
    return new ConversionCompleted(fileName.withExtension(targetFormat), token);
  }
}
