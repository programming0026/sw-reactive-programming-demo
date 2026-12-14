package com.juniverse.converter.infrastructure.storage;

import com.juniverse.converter.application.port.out.DownloadTokenStore;
import com.juniverse.converter.application.port.out.TempDirectoryGateway;
import com.juniverse.converter.domain.model.DownloadEntry;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * @author ajuarez
 */
@Component
@Slf4j
public class InMemoryDownloadTokenStore implements DownloadTokenStore {

  private final ConcurrentHashMap<String, DownloadEntry> store = new ConcurrentHashMap<>();
  private final TempDirectoryGateway tempDirectoryGateway;
  private final Duration tokenTtl;

  /**
   * Creates the store.
   *
   * @param tempDirectoryGateway the gateway used to delete expired files
   * @param tokenTtl how long a token stays valid
   */
  public InMemoryDownloadTokenStore(
      TempDirectoryGateway tempDirectoryGateway,
      @Value("${audio-converter.download-ttl:PT10M}") Duration tokenTtl) {
    this.tempDirectoryGateway = tempDirectoryGateway;
    this.tokenTtl = tokenTtl;
  }

  /**
   * Registers the file with a random token that expires after the configured time-to-live.
   *
   * @param filePath the converted file
   * @return the download token
   */
  @Override
  public String register(Path filePath) {
    String token = UUID.randomUUID().toString();
    store.put(token, new DownloadEntry(filePath, Instant.now().plus(tokenTtl)));
    return token;
  }

  /**
   * Consumes the token (single use). If it has already expired, deletes the file and returns empty.
   */
  @Override
  public Optional<Path> retrieve(String token) {
    DownloadEntry entry = store.remove(token);
    if (entry == null) {
      return Optional.empty();
    }
    if (entry.isExpired(Instant.now())) {
      tempDirectoryGateway.delete(entry.path().getParent());
      return Optional.empty();
    }
    return Optional.of(entry.path());
  }

  /** Deletes the files whose token expired without being downloaded. */
  @Scheduled(fixedDelayString = "${audio-converter.cleanup-interval:PT5M}")
  public void evictExpired() {
    Instant now = Instant.now();
    store.forEach(
        (token, entry) -> {
          if (entry.isExpired(now) && store.remove(token, entry)) {
            log.info("Download token expired, deleting {}", entry.path().getFileName());
            tempDirectoryGateway.delete(entry.path().getParent());
          }
        });
  }
}
