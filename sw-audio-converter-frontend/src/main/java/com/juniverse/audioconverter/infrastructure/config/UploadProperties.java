package com.juniverse.audioconverter.infrastructure.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.util.unit.DataSize;

/**
 * Limits applied to the files chosen by the user.
 *
 * @param maxFileSize the largest accepted file
 * @param allowedExtensions the accepted file extensions, without the dot
 * @author ajuarez
 */
@ConfigurationProperties("audio-converter.upload")
public record UploadProperties(
    @DefaultValue("200MB") DataSize maxFileSize,
    @DefaultValue({"mp3", "wav", "ogg", "aac", "flac", "wma", "m4a", "opus"})
        List<String> allowedExtensions) {}
