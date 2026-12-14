package com.juniverse.converter.infrastructure.storage;

import com.juniverse.converter.application.port.out.TempDirectoryGateway;
import com.juniverse.converter.domain.exception.AudioConversionException;
import com.juniverse.converter.domain.exception.ErrorCode;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.stream.Stream;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

/**
 * Manages the temporary conversion directories under a private base directory. It only deletes
 * paths located inside that base directory and never follows symbolic links.
 *
 * @author ajuarez
 */
@Component
@Slf4j
public class LocalTempDirectoryGateway implements TempDirectoryGateway {

  private static final String DIRECTORY_PREFIX = "audio-converter-";

  private final Path baseDirectory;
  private final Duration maxAge;

  /**
   * Creates the gateway.
   *
   * @param baseDirectory the private base directory for the temporary directories
   * @param maxAge the inactivity time after which a directory is purged
   */
  public LocalTempDirectoryGateway(
      @Value("${audio-converter.temp-dir:${user.home}/.audio-converter}") Path baseDirectory,
      @Value("${audio-converter.temp-max-age:PT1H}") Duration maxAge) {
    this.baseDirectory = baseDirectory.toAbsolutePath().normalize();
    this.maxAge = maxAge;
  }

  /**
   * Creates the base directory if needed and a new temporary directory inside it.
   *
   * @return the created directory
   * @throws IOException if the directory cannot be created
   */
  public Path createTempDirectory() throws IOException {
    Files.createDirectories(baseDirectory);
    return Files.createTempDirectory(baseDirectory, DIRECTORY_PREFIX);
  }

  /**
   * Creates the temporary directory on the {@code boundedElastic} scheduler. An I/O failure is
   * translated to an {@link AudioConversionException}.
   *
   * @return the created directory
   */
  @Override
  public Mono<Path> create() {
    return Mono.fromCallable(this::createTempDirectory)
        .subscribeOn(Schedulers.boundedElastic())
        .onErrorMap(
            IOException.class,
            e ->
                new AudioConversionException(
                    ErrorCode.FILE_PROCESSING_ERROR, "Error creating the temporary directory", e));
  }

  /** Deletes a file or directory (recursively). Blocking operation. */
  @Override
  public void delete(Path path) {
    Path target = path.toAbsolutePath().normalize();
    if (!target.startsWith(baseDirectory) || target.equals(baseDirectory)) {
      log.warn("Skipped the deletion of a path outside the temporary directory: {}", target);
      return;
    }
    if (!Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
      return;
    }
    try {
      Files.walkFileTree(target, new RecursiveDeleteVisitor());
      log.debug("Temporary path deleted: {}", target);
    } catch (IOException e) {
      log.warn("Could not delete the temporary path {}: {}", target, e.getMessage());
    }
  }

  /** Deletes a file or directory without blocking the current thread. */
  @Override
  public void deleteAsync(Path path) {
    Schedulers.boundedElastic().schedule(() -> delete(path));
  }

  /**
   * Safety net: deletes directories with no recent activity (abandoned downloads, disconnected
   * clients or leftovers from a restart). It also runs at startup.
   */
  @Scheduled(fixedDelayString = "${audio-converter.cleanup-interval:PT5M}")
  public void purgeStaleDirectories() {
    if (!Files.isDirectory(baseDirectory, LinkOption.NOFOLLOW_LINKS)) {
      return;
    }
    Instant limit = Instant.now().minus(maxAge);
    try (DirectoryStream<Path> directories =
        Files.newDirectoryStream(baseDirectory, DIRECTORY_PREFIX + "*")) {
      for (Path directory : directories) {
        if (Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS)
            && lastActivity(directory).isBefore(limit)) {
          log.info("Deleting inactive temporary directory: {}", directory);
          delete(directory);
        }
      }
    } catch (IOException | UncheckedIOException e) {
      log.warn("Error cleaning the temporary directory {}: {}", baseDirectory, e.getMessage());
    }
  }

  /**
   * Most recent modification time of the directory or any of its files, so that a conversion that
   * is still writing its output is not deleted.
   */
  private Instant lastActivity(Path directory) throws IOException {
    try (Stream<Path> paths = Files.walk(directory)) {
      return paths.map(this::lastModified).max(Comparator.naturalOrder()).orElse(Instant.EPOCH);
    }
  }

  /**
   * Reads the last modification time without following symbolic links.
   *
   * @param path the path to inspect
   * @return the modification time, or the epoch if it cannot be read
   */
  private Instant lastModified(Path path) {
    try {
      return Files.getLastModifiedTime(path, LinkOption.NOFOLLOW_LINKS).toInstant();
    } catch (IOException e) {
      return Instant.EPOCH;
    }
  }
}
