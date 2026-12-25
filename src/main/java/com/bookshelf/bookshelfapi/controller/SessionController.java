package com.bookshelf.bookshelfapi.controller;

import com.bookshelf.bookshelfapi.i18n.Messages;
import com.bookshelf.bookshelfapi.logging.LogSupport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.LinkedHashMap;
import java.util.Map;

// Used by the staff sign-in form to check HTTP Basic credentials without changing data
@RestController
public class SessionController {

    private static final Logger log = LoggerFactory.getLogger(SessionController.class);

    private final Messages messages;

    public SessionController(Messages messages) {
        this.messages = messages;
    }

    @GetMapping("/api/session")
    public Map<String, String> currentUser(Principal principal) {
        log.info("Staff session confirmed for user '{}'", LogSupport.safe(principal.getName()));
        Map<String, String> body = new LinkedHashMap<>();
        body.put("username", principal.getName());
        body.put("message", messages.get("status.session", principal.getName()));
        return body;
    }
}
