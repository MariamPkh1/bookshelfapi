package com.bookshelf.bookshelfapi.i18n;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.LocaleResolver;

import java.util.List;
import java.util.Locale;

// Language selection: ?lang= first, then Accept-Language, then Georgian.
// An unsupported language falls back to Georgian.
public class ApiLocaleResolver implements LocaleResolver {

    public static final Locale GEORGIAN = Locale.forLanguageTag("ka");
    public static final Locale ENGLISH = Locale.ENGLISH;
    public static final Locale DEFAULT = GEORGIAN;
    public static final List<Locale> SUPPORTED = List.of(GEORGIAN, ENGLISH);
    public static final String PARAM = "lang";

    @Override
    public Locale resolveLocale(HttpServletRequest request) {
        String lang = request.getParameter(PARAM);
        if (lang != null && !lang.isBlank()) {
            Locale chosen = supported(lang.trim());
            return chosen != null ? chosen : DEFAULT;
        }

        String header = request.getHeader("Accept-Language");
        if (header != null && !header.isBlank()) {
            try {
                for (Locale.LanguageRange range : Locale.LanguageRange.parse(header)) {
                    if (range.getWeight() <= 0) {
                        continue;
                    }
                    Locale chosen = supported(range.getRange());
                    if (chosen != null) {
                        return chosen;
                    }
                }
            } catch (IllegalArgumentException ignored) {
                // Malformed Accept-Language: use the default
            }
        }
        return DEFAULT;
    }

    @Override
    public void setLocale(HttpServletRequest request, HttpServletResponse response, Locale locale) {
        throw new UnsupportedOperationException("The language is chosen per request with ?lang= or Accept-Language");
    }

    private static Locale supported(String tag) {
        String language = Locale.forLanguageTag(tag.replace('_', '-')).getLanguage();
        for (Locale locale : SUPPORTED) {
            if (locale.getLanguage().equals(language)) {
                return locale;
            }
        }
        return null;
    }
}
