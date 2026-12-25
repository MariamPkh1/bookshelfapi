package com.bookshelf.bookshelfapi.i18n;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ApiLocaleResolverTest {

    private final ApiLocaleResolver resolver = new ApiLocaleResolver();

    @Test
    void defaultsToGeorgianWithoutLanguageHints() {
        assertEquals(ApiLocaleResolver.GEORGIAN, resolver.resolveLocale(new MockHttpServletRequest()));
    }

    @Test
    void queryParameterWinsOverAcceptLanguage() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setParameter("lang", "en");
        request.addHeader("Accept-Language", "ka");
        assertEquals(ApiLocaleResolver.ENGLISH, resolver.resolveLocale(request));
    }

    @Test
    void acceptLanguageIsUsedWithoutQueryParameter() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Accept-Language", "en-US,en;q=0.9");
        assertEquals(ApiLocaleResolver.ENGLISH, resolver.resolveLocale(request));
    }

    @Test
    void firstSupportedAcceptLanguageIsChosen() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Accept-Language", "fr-FR,en;q=0.8");
        assertEquals(ApiLocaleResolver.ENGLISH, resolver.resolveLocale(request));
    }

    @Test
    void unsupportedLanguageFallsBackToGeorgian() {
        MockHttpServletRequest query = new MockHttpServletRequest();
        query.setParameter("lang", "xx");
        query.addHeader("Accept-Language", "en");
        assertEquals(ApiLocaleResolver.GEORGIAN, resolver.resolveLocale(query));

        MockHttpServletRequest header = new MockHttpServletRequest();
        header.addHeader("Accept-Language", "de-DE");
        assertEquals(ApiLocaleResolver.GEORGIAN, resolver.resolveLocale(header));
    }
}
