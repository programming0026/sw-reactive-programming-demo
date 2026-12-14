package com.juniverse.converter;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * @author ajuarez
 */
@SpringBootApplication
@EnableScheduling
public class SwfReactiveConverterApplication {

  /**
   * Starts the reactive audio converter application.
   *
   * @param args command line arguments
   */
  public static void main(String[] args) {
    SpringApplication.run(SwfReactiveConverterApplication.class, args);
  }
}
