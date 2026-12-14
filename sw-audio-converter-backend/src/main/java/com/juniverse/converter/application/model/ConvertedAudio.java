package com.juniverse.converter.application.model;

import org.springframework.core.io.buffer.DataBuffer;
import reactor.core.publisher.Flux;

/**
 * A converted file ready to be sent to the client. Its temporary files are deleted when {@code
 * content} ends, fails or is cancelled.
 *
 * @param filename the name of the file
 * @param sizeBytes the size of the file in bytes
 * @param content the file content
 * @author ajuarez
 */
public record ConvertedAudio(String filename, long sizeBytes, Flux<DataBuffer> content) {}
