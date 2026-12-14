package com.juniverse.audioconverter.infrastructure.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Connection settings of the audio converter API.
 *
 * @param baseUrl the API root, including the {@code /api} prefix
 * @param connectTimeout the maximum time to establish a connection
 * @author ajuarez
 */
@ConfigurationProperties("audio-converter.backend")
public record BackendProperties(
    @DefaultValue("http://localhost:8888/api") String baseUrl,
    @DefaultValue("5s") Duration connectTimeout) {

  /**
   * Returns the API root without a trailing slash.
   *
   * @return the normalized base URL
   */
  public String normalizedBaseUrl() {
    return baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
  }
}
