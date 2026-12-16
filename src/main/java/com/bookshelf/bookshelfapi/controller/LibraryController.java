package com.bookshelf.bookshelfapi.controller;

import com.bookshelf.bookshelfapi.config.LibraryProperties;
import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

// Shows that @ConfigurationProperties and active Spring profiles are wired correctly
@RestController
public class LibraryController {

    private final LibraryProperties libraryProperties;
    private final Environment environment;

    public LibraryController(LibraryProperties libraryProperties, Environment environment) {
        this.libraryProperties = libraryProperties;
        this.environment = environment;
    }

    // GET /api/library -> { "name": "...", "defaultLoanDays": 14, "activeProfiles": ["dev"] }
    @GetMapping("/api/library")
    public Map<String, Object> libraryInfo() {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("name", libraryProperties.name());
        info.put("defaultLoanDays", libraryProperties.defaultLoanDays());
        info.put("activeProfiles", Arrays.asList(environment.getActiveProfiles()));
        return info;
    }
}
