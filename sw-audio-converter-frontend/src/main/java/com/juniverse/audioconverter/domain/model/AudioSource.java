package com.juniverse.audioconverter.domain.model;

import org.springframework.core.io.buffer.DataBuffer;
import reactor.core.publisher.Flux;

/**
 * An audio file received from the user, as a stream of bytes. The content is not stored: it flows
 * from the request to the conversion API.
 *
 * @param fileName the original file name
 * @param content the content of the file
 * @author ajuarez
 */
public record AudioSource(String fileName, Flux<DataBuffer> content) {}
