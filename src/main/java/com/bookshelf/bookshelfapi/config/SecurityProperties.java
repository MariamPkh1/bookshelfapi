package com.bookshelf.bookshelfapi.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

// Bound from app.security.* in application.properties (and profile-specific files)
@ConfigurationProperties(prefix = "app.security")
public record SecurityProperties(
        String staffUsername,
        String staffPassword
) {}
