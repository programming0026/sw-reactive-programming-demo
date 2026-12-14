package com.juniverse.converter.domain.model;

/**
 * The conversion finished and the result can be downloaded once.
 *
 * @param filename the name of the converted file
 * @param downloadToken the single-use token to download it
 * @author ajuarez
 */
public record ConversionCompleted(String filename, String downloadToken)
    implements ConversionEvent {}
