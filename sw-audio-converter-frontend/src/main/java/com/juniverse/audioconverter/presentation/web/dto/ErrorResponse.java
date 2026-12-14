package com.juniverse.audioconverter.presentation.web.dto;

/**
 * Description of an error, sent as a JSON body or as the payload of the {@code error} event.
 *
 * @param errorCode the machine readable error code
 * @param message the human readable description
 * @author ajuarez
 */
public record ErrorResponse(String errorCode, String message) {}
