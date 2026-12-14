package com.juniverse.audioconverter.presentation.web.dto;

/**
 * Payload of the {@code progress} event sent to the browser.
 *
 * @param progress the progress between 0 and 100
 * @author ajuarez
 */
public record ProgressResponse(double progress) {}
