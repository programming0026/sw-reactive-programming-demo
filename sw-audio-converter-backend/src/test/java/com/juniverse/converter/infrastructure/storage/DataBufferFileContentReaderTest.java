package com.juniverse.converter.infrastructure.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.buffer.DataBufferUtils;
import reactor.test.StepVerifier;

/**
 * @author ajuarez
 */
class DataBufferFileContentReaderTest {

  /** Temporary root directory managed by JUnit. */
  @TempDir private Path root;

  /** Gateway that creates and deletes the temporary directories. */
  private LocalTempDirectoryGateway tempDirectoryGateway;

  /** Reader under test. */
  private DataBufferFileContentReader reader;

  /** Creates the reader over a private base directory. */
  @BeforeEach
  void setUp() {
    tempDirectoryGateway = new LocalTempDirectoryGateway(root.resolve("base"), Duration.ofHours(1));
    reader = new DataBufferFileContentReader(tempDirectoryGateway);
  }

  /** Verifies that the file is streamed and that its directory is deleted when the stream ends. */
  @Test
  void readAndDelete_streamsTheFileAndDeletesTheDirectoryWhenDone() throws Exception {
    Path dir = tempDirectoryGateway.createTempDirectory();
    Path file = Files.writeString(dir.resolve("song.wav"), "audio");
    StepVerifier.create(
            reader
                .readAndDelete(file, dir)
                .map(
                    buffer -> {
                      String text = buffer.toString(StandardCharsets.UTF_8);
                      DataBufferUtils.release(buffer);
                      return text;
                    }))
        .expectNext("audio")
        .verifyComplete();
    await().atMost(Duration.ofSeconds(2)).until(() -> Files.notExists(dir));
    assertThat(dir).doesNotExist();
  }

  /** Verifies that the directory is deleted even when the client cancels the transfer. */
  @Test
  void readAndDelete_whenCancelled_deletesTheDirectory() throws Exception {
    Path dir = tempDirectoryGateway.createTempDirectory();
    Path file = Files.writeString(dir.resolve("song.wav"), "audio");
    StepVerifier.create(reader.readAndDelete(file, dir)).thenCancel().verify();
    await().atMost(Duration.ofSeconds(2)).until(() -> Files.notExists(dir));
  }
}
