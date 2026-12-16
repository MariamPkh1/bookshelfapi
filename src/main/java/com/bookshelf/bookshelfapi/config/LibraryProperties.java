package com.bookshelf.bookshelfapi.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

// Bound from app.library.* — change values in properties without editing Java code
@ConfigurationProperties(prefix = "app.library")
public record LibraryProperties(
        String name,
        int defaultLoanDays
) {}
