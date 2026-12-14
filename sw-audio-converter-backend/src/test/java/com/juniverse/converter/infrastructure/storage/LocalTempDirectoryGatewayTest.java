package com.juniverse.converter.infrastructure.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.juniverse.converter.domain.exception.AudioConversionException;
import com.juniverse.converter.domain.exception.ErrorCode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import reactor.test.StepVerifier;

/**
 * @author ajuarez
 */
class LocalTempDirectoryGatewayTest {

  /** Temporary root directory managed by JUnit. */
  @TempDir private Path root;

  /** Base directory used by the service under test. */
  private Path baseDir;

  /** Service under test. */
  private LocalTempDirectoryGateway service;

  /** Creates the service over a private base directory. */
  @BeforeEach
  void setUp() {
    baseDir = root.resolve("base");
    service = new LocalTempDirectoryGateway(baseDir, Duration.ofHours(1));
  }

  /** Verifies that the temporary directory is created inside the base directory. */
  @Test
  void createTempDirectory_createsDirectoryInsideBase() throws Exception {
    Path dir = service.createTempDirectory();
    assertThat(dir).isDirectory().startsWith(baseDir);
    assertThat(dir.getFileName().toString()).startsWith("audio-converter-");
  }

  /** Verifies that a directory is deleted with all its content. */
  @Test
  void delete_removesDirectoryRecursively() throws Exception {
    Path dir = service.createTempDirectory();
    Files.writeString(dir.resolve("input.mp3"), "a");
    Files.createDirectories(dir.resolve("nested"));
    Files.writeString(dir.resolve("nested/output.wav"), "b");
    service.delete(dir);
    assertThat(dir).doesNotExist();
    assertThat(baseDir).isDirectory();
  }

  /** Verifies that paths outside the base directory are never deleted. */
  @Test
  void delete_ignoresPathsOutsideBaseDirectory() throws Exception {
    Path outside = Files.writeString(root.resolve("outside.txt"), "keep me");
    Files.createDirectories(baseDir);
    service.delete(outside);
    service.delete(baseDir.resolve("../outside.txt"));
    service.delete(baseDir);
    assertThat(outside).exists();
    assertThat(baseDir).isDirectory();
  }

  /** Verifies that deleting a missing path does not fail. */
  @Test
  void delete_whenPathDoesNotExist_doesNothing() {
    service.delete(baseDir.resolve("audio-converter-missing"));
    assertThat(baseDir.resolve("audio-converter-missing")).doesNotExist();
  }

  /** Verifies that the asynchronous deletion removes the directory in the background. */
  @Test
  void deleteAsync_removesDirectoryInTheBackground() throws Exception {
    Path dir = service.createTempDirectory();
    Files.writeString(dir.resolve("output.wav"), "converted");
    service.deleteAsync(dir);
    await().atMost(Duration.ofSeconds(2)).until(() -> Files.notExists(dir));
    assertThat(dir).doesNotExist();
  }

  /** Verifies that the purge removes only the directories without recent activity. */
  @Test
  void purgeStaleDirectories_removesOnlyInactiveDirectories() throws Exception {
    Path stale = service.createTempDirectory();
    Path staleFile = Files.writeString(stale.resolve("old.wav"), "old");
    FileTime twoHoursAgo = FileTime.from(Instant.now().minus(Duration.ofHours(2)));
    Files.setLastModifiedTime(staleFile, twoHoursAgo);
    Files.setLastModifiedTime(stale, twoHoursAgo);
    Path recent = service.createTempDirectory();
    Files.writeString(recent.resolve("new.wav"), "new");
    Path unrelated = Files.createDirectories(baseDir.resolve("other-dir"));
    Files.setLastModifiedTime(unrelated, twoHoursAgo);
    service.purgeStaleDirectories();
    assertThat(stale).doesNotExist();
    assertThat(recent).isDirectory();
    assertThat(unrelated).isDirectory();
  }

  /** Verifies that a directory with a recently written file is not purged. */
  @Test
  void purgeStaleDirectories_keepsDirectoryWithRecentlyWrittenFile() throws Exception {
    Path dir = service.createTempDirectory();
    Files.writeString(dir.resolve("output.wav"), "still encoding");
    Files.setLastModifiedTime(dir, FileTime.from(Instant.now().minus(Duration.ofHours(2))));
    service.purgeStaleDirectories();
    assertThat(dir).isDirectory();
  }

  /** Verifies that the purge does nothing when the base directory does not exist. */
  @Test
  void purgeStaleDirectories_whenBaseDoesNotExist_doesNothing() {
    service.purgeStaleDirectories();
    assertThat(baseDir).doesNotExist();
  }

  /** Verifies that the reactive variant creates the directory inside the base directory. */
  @Test
  void create_createsDirectoryInsideBase() {
    StepVerifier.create(service.create())
        .assertNext(
            dir -> {
              assertThat(dir).isDirectory();
              assertThat(dir).hasParentRaw(baseDir);
            })
        .verifyComplete();
  }

  /** Verifies that an I/O failure is translated to FILE_PROCESSING_ERROR. */
  @Test
  void create_whenBaseIsAFile_failsWithFileProcessingError() throws Exception {
    Path baseAsFile = Files.writeString(root.resolve("not-a-directory"), "x");
    LocalTempDirectoryGateway broken =
        new LocalTempDirectoryGateway(baseAsFile, Duration.ofHours(1));
    StepVerifier.create(broken.create())
        .expectErrorSatisfies(
            e -> {
              assertThat(e).isInstanceOf(AudioConversionException.class);
              assertThat(((AudioConversionException) e).getErrorCode())
                  .isEqualTo(ErrorCode.FILE_PROCESSING_ERROR);
            })
        .verify();
  }
}
