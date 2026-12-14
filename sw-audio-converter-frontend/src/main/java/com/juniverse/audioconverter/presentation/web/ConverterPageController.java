package com.juniverse.audioconverter.presentation.web;

import com.juniverse.audioconverter.domain.model.AudioFormat;
import com.juniverse.audioconverter.infrastructure.config.UploadProperties;
import java.time.Year;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.stream.Collectors;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Serves the converter page.
 *
 * @author ajuarez
 */
@Controller
public class ConverterPageController {
  /** Limits applied to the files chosen by the user. */
  private final UploadProperties uploadProperties;

  /**
   * Creates the controller.
   *
   * @param uploadProperties the upload limits
   */
  public ConverterPageController(UploadProperties uploadProperties) {
    this.uploadProperties = uploadProperties;
  }

  /**
   * Renders the page.
   *
   * @param model the model of the view
   * @return the name of the template
   */
  @GetMapping("/")
  public String index(Model model) {
    model.addAttribute("formats", Arrays.asList(AudioFormat.values()));
    model.addAttribute("maxFileSize", uploadProperties.maxFileSize().toBytes());
    model.addAttribute("allowedExtensions", String.join(",", uploadProperties.allowedExtensions()));
    model.addAttribute(
        "acceptedExtensions",
        uploadProperties.allowedExtensions().stream()
            .map(extension -> "." + extension)
            .collect(Collectors.joining(",")));
    model.addAttribute("year", String.valueOf(Year.now(ZoneOffset.UTC).getValue()));
    return "index";
  }
}
