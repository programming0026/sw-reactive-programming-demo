package com.juniverse.audioconverter.domain.model;

/**
 * Advance of a running conversion.
 *
 * @param percentage the progress between 0 and 100
 * @author ajuarez
 */
public record ConversionProgress(double percentage) implements ConversionEvent {}
