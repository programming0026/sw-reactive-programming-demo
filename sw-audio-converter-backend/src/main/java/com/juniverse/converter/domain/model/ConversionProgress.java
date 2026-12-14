package com.juniverse.converter.domain.model;

/**
 * The encoder advanced.
 *
 * @param percentage the progress, from 0 to 100
 * @author ajuarez
 */
public record ConversionProgress(double percentage) implements ConversionEvent {}
