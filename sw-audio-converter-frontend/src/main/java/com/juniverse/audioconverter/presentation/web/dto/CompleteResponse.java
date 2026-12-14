package com.juniverse.audioconverter.presentation.web.dto;

/**
 * Payload of the {@code complete} event sent to the browser.
 *
 * @param filename the name of the converted file
 * @param downloadToken the single-use token needed to download it
 * @author ajuarez
 */
public record CompleteResponse(String filename, String downloadToken) {}
