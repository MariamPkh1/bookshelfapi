package com.bookshelf.bookshelfapi.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.Map;

// Used by the staff sign-in form to check HTTP Basic credentials without changing data
@RestController
public class SessionController {

    @GetMapping("/api/session")
    public Map<String, String> currentUser(Principal principal) {
        return Map.of("username", principal.getName());
    }
}
