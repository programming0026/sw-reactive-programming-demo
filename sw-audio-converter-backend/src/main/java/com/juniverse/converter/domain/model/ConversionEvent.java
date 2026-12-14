package com.juniverse.converter.domain.model;

/**
 * Something that happens while a file is being converted.
 *
 * @author ajuarez
 */
public sealed interface ConversionEvent permits ConversionProgress, ConversionCompleted {}
