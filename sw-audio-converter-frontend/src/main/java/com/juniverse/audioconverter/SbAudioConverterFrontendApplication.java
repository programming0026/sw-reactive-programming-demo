package com.juniverse.audioconverter;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Entry point of the audio converter frontend.
 *
 * @author ajuarez
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class SbAudioConverterFrontendApplication {

  /**
   * Starts the application.
   *
   * @param args the command line arguments
   */
  public static void main(String[] args) {
    SpringApplication.run(SbAudioConverterFrontendApplication.class, args);
  }
}
