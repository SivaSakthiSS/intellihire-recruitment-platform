package com.intellihire.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "intellihire.storage")
public record StorageProperties(
        String resumeDir
) {
}
