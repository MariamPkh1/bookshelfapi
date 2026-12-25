package com.bookshelf.bookshelfapi.controller;

import com.bookshelf.bookshelfapi.config.LibraryProperties;
import com.bookshelf.bookshelfapi.i18n.Messages;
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
    private final Messages messages;

    public LibraryController(LibraryProperties libraryProperties, Environment environment, Messages messages) {
        this.libraryProperties = libraryProperties;
        this.environment = environment;
        this.messages = messages;
    }

    // GET /api/library -> { "name": "...", "defaultLoanDays": 14, "activeProfiles": ["dev"], "message": "..." }
    @GetMapping("/api/library")
    public Map<String, Object> libraryInfo() {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("name", libraryProperties.name());
        info.put("message", messages.get("status.library", libraryProperties.name()));
        info.put("defaultLoanDays", libraryProperties.defaultLoanDays());
        info.put("activeProfiles", Arrays.asList(environment.getActiveProfiles()));
        return info;
    }
}
