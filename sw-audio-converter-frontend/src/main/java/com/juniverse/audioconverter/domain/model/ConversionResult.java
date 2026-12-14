package com.juniverse.audioconverter.domain.model;

/**
 * Successful end of a conversion.
 *
 * @param fileName the name of the converted file
 * @param downloadToken the single-use token needed to download it
 * @author ajuarez
 */
public record ConversionResult(String fileName, String downloadToken) implements ConversionEvent {}
