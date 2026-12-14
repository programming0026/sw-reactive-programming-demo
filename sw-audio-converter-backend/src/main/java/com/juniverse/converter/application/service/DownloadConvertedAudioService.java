package com.juniverse.converter.application.service;

import com.juniverse.converter.application.model.ConvertedAudio;
import com.juniverse.converter.application.port.in.DownloadConvertedAudioUseCase;
import com.juniverse.converter.application.port.out.DownloadTokenStore;
import com.juniverse.converter.application.port.out.FileContentReader;
import com.juniverse.converter.application.port.out.TempDirectoryGateway;
import com.juniverse.converter.domain.exception.AudioConversionException;
import com.juniverse.converter.domain.exception.ErrorCode;
import java.nio.file.Files;
import java.nio.file.Path;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

/**
 * @author ajuarez
 */
@Service
@RequiredArgsConstructor
public class DownloadConvertedAudioService implements DownloadConvertedAudioUseCase {

  private final DownloadTokenStore downloadTokenStore;
  private final TempDirectoryGateway tempDirectoryGateway;
  private final FileContentReader fileContentReader;

  /** {@inheritDoc} */
  @Override
  public Mono<ConvertedAudio> download(String token) {
    return Mono.fromCallable(() -> downloadTokenStore.retrieve(token))
        .subscribeOn(Schedulers.boundedElastic())
        .flatMap(
            optionalPath ->
                optionalPath
                    .map(this::toConvertedAudio)
                    .orElseGet(() -> Mono.error(invalidToken(token))));
  }

  /** Exposes the file as a stream that removes its directory when the transfer ends. */
  private Mono<ConvertedAudio> toConvertedAudio(Path path) {
    return Mono.fromCallable(
            () ->
                new ConvertedAudio(
                    path.getFileName().toString(),
                    Files.size(path),
                    fileContentReader.readAndDelete(path, path.getParent())))
        .subscribeOn(Schedulers.boundedElastic())
        .doOnError(e -> tempDirectoryGateway.deleteAsync(path.getParent()));
  }

  /**
   * Builds the error for a token that is unknown, expired or already used.
   *
   * @param token the rejected token
   * @return the exception with {@code FILE_PROCESSING_ERROR}
   */
  private AudioConversionException invalidToken(String token) {
    return new AudioConversionException(
        ErrorCode.FILE_PROCESSING_ERROR,
        "Download token is invalid, expired or already used: " + token);
  }
}
