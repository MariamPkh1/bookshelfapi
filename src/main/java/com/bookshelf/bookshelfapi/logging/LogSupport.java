package com.bookshelf.bookshelfapi.logging;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.regex.Pattern;

// Keeps log values safe: no line breaks (log injection), no full email addresses, bounded length
public final class LogSupport {

    public static final String REQUEST_ID = "requestId";
    public static final String USER = "user";

    private static final Pattern EMAIL = Pattern.compile("([A-Za-z0-9._%+-])[A-Za-z0-9._%+-]*@([A-Za-z0-9.-]+\\.[A-Za-z]{2,})");
    private static final int MAX_LENGTH = 200;

    private LogSupport() {
    }

    public static String safe(Object value) {
        if (value == null) {
            return "null";
        }
        String text = String.valueOf(value)
                .replace('\r', ' ')
                .replace('\n', ' ')
                .replace('\t', ' ');
        text = EMAIL.matcher(text).replaceAll("$1***@$2");
        if (text.length() > MAX_LENGTH) {
            return text.substring(0, MAX_LENGTH) + "...";
        }
        return text;
    }

    // The signed-in staff username, or "anonymous" for public requests
    public static String currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return "anonymous";
        }
        return safe(auth.getName());
    }
}
