package com.juniverse.converter.infrastructure.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * @author ajuarez
 */
@Configuration
public class OpenApiConfig {

  /**
   * Defines the title, description and version shown in Swagger UI.
   *
   * @return the OpenAPI metadata
   */
  @Bean
  public OpenAPI openAPI() {
    return new OpenAPI()
        .info(
            new Info()
                .title("SW Audio Converter API")
                .description(
                    "API reactiva para convertir archivos de audio entre formatos: MP3, WAV, OGG, AAC, FLAC, WMA")
                .version("1.0.1"));
  }
}
