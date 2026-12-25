package com.bookshelf.bookshelfapi.i18n;

import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

@Component
public class Messages {

    public static final String STATUS_HEADER = "X-Status-Message";

    private final MessageSource messageSource;

    public Messages(MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    public String get(String key, Object... args) {
        return get(key, LocaleContextHolder.getLocale(), args);
    }

    public String get(String key, Locale locale, Object... args) {
        return messageSource.getMessage(key, stringify(args), key, locale);
    }

    // HTTP headers cannot carry Georgian text directly, so the status message is percent-encoded UTF-8
    public String headerValue(String key, Object... args) {
        return URLEncoder.encode(get(key, args), StandardCharsets.UTF_8).replace("+", "%20");
    }

    public ResponseEntity<Map<String, Object>> statusBody(int status, String key, Object... args) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", status);
        body.put("message", get(key, args));
        return ResponseEntity.status(status)
                .header(STATUS_HEADER, headerValue(key, args))
                .body(body);
    }

    // Numbers are passed as text so MessageFormat does not add thousands separators to ids
    private static Object[] stringify(Object[] args) {
        Object[] result = new Object[args.length];
        for (int i = 0; i < args.length; i++) {
            result[i] = args[i] == null ? "" : String.valueOf(args[i]);
        }
        return result;
    }
}
