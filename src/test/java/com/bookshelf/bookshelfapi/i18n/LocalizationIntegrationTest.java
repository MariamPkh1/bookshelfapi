package com.bookshelf.bookshelfapi.i18n;

import com.bookshelf.bookshelfapi.model.AppUser;
import com.bookshelf.bookshelfapi.repository.AppUserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.MessageSource;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class LocalizationIntegrationTest {

    private static final String VISITOR = "i18n-test-visitor";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private MessageSource messageSource;

    @Autowired
    private AppUserRepository users;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @AfterEach
    void cleanUp() {
        users.findByUsernameIgnoreCase(VISITOR).ifPresent(users::delete);
    }

    private static String basic(String username, String password) {
        return "Basic " + Base64.getEncoder().encodeToString((username + ":" + password).getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void missingLanguageDefaultsToGeorgian() throws Exception {
        mvc.perform(get("/api/books/999999"))
                .andExpect(status().isNotFound())
                .andExpect(header().string("Content-Language", "ka"))
                .andExpect(jsonPath("$.error").value("ვერ მოიძებნა"))
                .andExpect(jsonPath("$.message").value("წიგნი ვერ მოიძებნა, id: 999999"));
    }

    @Test
    void langQueryParameterSelectsEnglish() throws Exception {
        mvc.perform(get("/api/books/999999").param("lang", "en"))
                .andExpect(status().isNotFound())
                .andExpect(header().string("Content-Language", "en"))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Book not found with id: 999999"));
    }

    @Test
    void acceptLanguageSelectsEnglish() throws Exception {
        mvc.perform(get("/api/books/999999").header("Accept-Language", "en"))
                .andExpect(status().isNotFound())
                .andExpect(header().string("Content-Language", "en"))
                .andExpect(jsonPath("$.message").value("Book not found with id: 999999"));
    }

    @Test
    void langQueryParameterOverridesAcceptLanguage() throws Exception {
        mvc.perform(get("/api/books/999999").param("lang", "ka").header("Accept-Language", "en"))
                .andExpect(status().isNotFound())
                .andExpect(header().string("Content-Language", "ka"))
                .andExpect(jsonPath("$.message").value("წიგნი ვერ მოიძებნა, id: 999999"));
    }

    @Test
    void unsupportedLanguageFallsBackToGeorgian() throws Exception {
        mvc.perform(get("/api/books/999999").param("lang", "xx"))
                .andExpect(status().isNotFound())
                .andExpect(header().string("Content-Language", "ka"))
                .andExpect(jsonPath("$.message").value("წიგნი ვერ მოიძებნა, id: 999999"));

        mvc.perform(get("/api/books/999999").header("Accept-Language", "fr"))
                .andExpect(status().isNotFound())
                .andExpect(header().string("Content-Language", "ka"))
                .andExpect(jsonPath("$.message").value("წიგნი ვერ მოიძებნა, id: 999999"));
    }

    @Test
    void messageBundleFallsBackToGeorgian() {
        assertEquals("წიგნი ვერ მოიძებნა, id: 7",
                messageSource.getMessage("book.notFound", new Object[]{"7"}, Locale.FRENCH));
    }

    @Test
    void validationMessagesAreTranslated() throws Exception {
        String body = "{\"name\":\"Valid\",\"description\":\"" + "x".repeat(256) + "\"}";
        mvc.perform(post("/api/categories").param("lang", "ka")
                        .header("Authorization", basic("staff", "staffpass123"))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(header().string("Content-Language", "ka"))
                .andExpect(jsonPath("$.error").value("ვალიდაცია ვერ გაიარა"))
                .andExpect(jsonPath("$.errors.description").value("აღწერა არ უნდა აღემატებოდეს 255 სიმბოლოს"));

        mvc.perform(post("/api/categories").param("lang", "en")
                        .header("Authorization", basic("staff", "staffpass123"))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Failed"))
                .andExpect(jsonPath("$.errors.description").value("Description cannot exceed 255 characters"));
    }

    @Test
    void unauthorizedResponseIsTranslated() throws Exception {
        mvc.perform(get("/api/session").param("lang", "ka"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("Content-Language", "ka"))
                .andExpect(jsonPath("$.message").value("საჭიროა პერსონალის ავტორიზაცია"));

        mvc.perform(get("/api/session").param("lang", "en"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Staff login required"));

        mvc.perform(get("/api/session").param("lang", "ka")
                        .header("Authorization", basic("staff", "wrong-password")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("საჭიროა პერსონალის ავტორიზაცია"));
    }

    @Test
    void forbiddenResponseIsTranslated() throws Exception {
        users.save(new AppUser(VISITOR, passwordEncoder.encode("visitor-pass"), "VISITOR"));

        mvc.perform(post("/api/categories").param("lang", "en")
                        .header("Authorization", basic(VISITOR, "visitor-pass"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Nope\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Forbidden"))
                .andExpect(jsonPath("$.message").value("You do not have permission to perform this action"));

        mvc.perform(post("/api/categories").param("lang", "ka")
                        .header("Authorization", basic(VISITOR, "visitor-pass"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Nope\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("ამ მოქმედების შესრულების უფლება არ გაქვთ"));
    }

    @Test
    void statusMessagesAreTranslated() throws Exception {
        mvc.perform(get("/api/library").param("lang", "en"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Welcome to BookShelf Library"));

        mvc.perform(get("/api/session").param("lang", "en")
                        .header("Authorization", basic("staff", "staffpass123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("You are signed in as staff"));
    }

    @Test
    void swaggerDocumentsLanguageParameters() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/library'].get.parameters[?(@.name == 'lang')]").exists())
                .andExpect(jsonPath("$.paths['/api/library'].get.parameters[?(@.name == 'Accept-Language')]").exists());
    }
}
