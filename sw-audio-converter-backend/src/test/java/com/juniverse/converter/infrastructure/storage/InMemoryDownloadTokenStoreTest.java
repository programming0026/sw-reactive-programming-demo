package com.juniverse.converter.infrastructure.storage;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * @author ajuarez
 */
class InMemoryDownloadTokenStoreTest {

  /** Base directory where the temporary directories are created. */
  @TempDir private Path baseDir;

  /** Real directory service used by the store under test. */
  private LocalTempDirectoryGateway tempDirectoryService;

  /** Creates the directory service the stores of each test depend on. */
  @BeforeEach
  void setUp() {
    tempDirectoryService = new LocalTempDirectoryGateway(baseDir, Duration.ofHours(1));
  }

  /** Verifies that a token can be used only once. */
  @Test
  void retrieve_returnsPathOnlyOnce() throws Exception {
    InMemoryDownloadTokenStore store =
        new InMemoryDownloadTokenStore(tempDirectoryService, Duration.ofMinutes(10));
    Path file = createOutputFile();
    String token = store.register(file);
    assertThat(store.retrieve(token)).contains(file);
    assertThat(store.retrieve(token)).isEmpty();
  }

  /** Verifies that an unknown token returns empty. */
  @Test
  void retrieve_whenTokenUnknown_returnsEmpty() {
    InMemoryDownloadTokenStore store =
        new InMemoryDownloadTokenStore(tempDirectoryService, Duration.ofMinutes(10));
    assertThat(store.retrieve("unknown")).isEmpty();
  }

  /** Verifies that an expired token returns empty and deletes its file. */
  @Test
  void retrieve_whenTokenExpired_deletesFileAndReturnsEmpty() throws Exception {
    InMemoryDownloadTokenStore store =
        new InMemoryDownloadTokenStore(tempDirectoryService, Duration.ofMillis(-1));
    Path file = createOutputFile();
    String token = store.register(file);
    assertThat(store.retrieve(token)).isEmpty();
    assertThat(file.getParent()).doesNotExist();
  }

  /**
   * Verifies that the scheduled eviction deletes the expired files and invalidates their tokens.
   */
  @Test
  void evictExpired_deletesExpiredFilesAndInvalidatesTokens() throws Exception {
    InMemoryDownloadTokenStore store =
        new InMemoryDownloadTokenStore(tempDirectoryService, Duration.ofMillis(-1));
    Path file = createOutputFile();
    String token = store.register(file);
    store.evictExpired();
    assertThat(file.getParent()).doesNotExist();
    assertThat(store.retrieve(token)).isEmpty();
  }

  /** Verifies that the scheduled eviction keeps the entries that have not expired. */
  @Test
  void evictExpired_keepsValidEntries() throws Exception {
    InMemoryDownloadTokenStore store =
        new InMemoryDownloadTokenStore(tempDirectoryService, Duration.ofMinutes(10));
    Path file = createOutputFile();
    String token = store.register(file);
    store.evictExpired();
    assertThat(file).exists();
    assertThat(store.retrieve(token)).contains(file);
  }

  /**
   * Creates a converted file inside a temporary directory.
   *
   * @return the created file
   */
  private Path createOutputFile() throws Exception {
    Path dir = tempDirectoryService.createTempDirectory();
    return Files.writeString(dir.resolve("output.wav"), "converted");
  }
}
