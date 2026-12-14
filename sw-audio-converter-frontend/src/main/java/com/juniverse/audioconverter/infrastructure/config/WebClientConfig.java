package com.juniverse.audioconverter.infrastructure.config;

import io.netty.channel.ChannelOption;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

/**
 * Builds the reactive HTTP client used to talk to the audio converter API.
 *
 * @author ajuarez
 */
@Configuration(proxyBeanMethods = false)
public class WebClientConfig {

  /**
   * Creates the client pointing at the configured API.
   *
   * @param properties the API connection settings
   * @param builder the pre-configured client builder
   * @return the client with the connect timeout applied
   */
  @Bean
  public WebClient converterApiWebClient(BackendProperties properties, WebClient.Builder builder) {
    HttpClient httpClient =
        HttpClient.create()
            .option(
                ChannelOption.CONNECT_TIMEOUT_MILLIS,
                Math.toIntExact(properties.connectTimeout().toMillis()));
    return builder
        .baseUrl(properties.normalizedBaseUrl())
        .clientConnector(new ReactorClientHttpConnector(httpClient))
        .build();
  }
}
