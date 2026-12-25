package com.bookshelf.bookshelfapi.config;

import com.bookshelf.bookshelfapi.i18n.Messages;
import com.bookshelf.bookshelfapi.logging.AuthenticatedUserLoggingFilter;
import com.bookshelf.bookshelfapi.logging.LogSupport;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.web.servlet.LocaleResolver;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Configuration
public class SecurityConfig {

    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, Messages messages, LocaleResolver localeResolver)
            throws Exception {
        // Used both when credentials are missing and when HTTP Basic rejects them
        AuthenticationEntryPoint entryPoint = (request, response, authException) -> {
            boolean credentialsSent = request.getHeader("Authorization") != null;
            log.warn("Rejected unauthenticated {} {} from {} ({})",
                    LogSupport.safe(request.getMethod()),
                    LogSupport.safe(request.getRequestURI()),
                    LogSupport.safe(request.getRemoteAddr()),
                    credentialsSent ? "invalid credentials" : "no credentials");
            writeError(request, response, HttpServletResponse.SC_UNAUTHORIZED,
                    "error.unauthorized", "error.unauthorized.detail", messages, localeResolver);
        };

        http
                // CSRF protection is for cookie sessions; this API is stateless HTTP Basic.
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Return 401 JSON without WWW-Authenticate so the page can show its own staff sign-in
                // instead of the browser's native Basic Auth popup.
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler((request, response, accessDenied) -> {
                            log.warn("Access denied for user '{}' on {} {}",
                                    LogSupport.currentUser(),
                                    LogSupport.safe(request.getMethod()),
                                    LogSupport.safe(request.getRequestURI()));
                            writeError(request, response, HttpServletResponse.SC_FORBIDDEN,
                                    "error.forbidden", "error.forbidden.detail", messages, localeResolver);
                        }))
                .addFilterAfter(new AuthenticatedUserLoggingFilter(), BasicAuthenticationFilter.class)
                .authorizeHttpRequests(auth -> auth
                        // Permit rules must come before anyRequest().authenticated()
                        .requestMatchers("/", "/index.html", "/favicon.ico").permitAll()
                        .requestMatchers("/error").permitAll()
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs", "/v3/api-docs/**").permitAll()
                        // Staff sign-in check; must stay authenticated even though other GETs are public
                        .requestMatchers("/api/session").authenticated()
                        // Anyone may read the catalog, covers, categories, tags and loans
                        .requestMatchers(HttpMethod.GET, "/api/**").permitAll()
                        // New or changing endpoints need a staff account; other signed-in roles get 403
                        .anyRequest().hasRole("STAFF"))
                .httpBasic(basic -> basic.authenticationEntryPoint(entryPoint));
        return http.build();
    }

    // Security errors are written here, outside MVC, so the language is resolved from the request directly
    private static void writeError(HttpServletRequest request, HttpServletResponse response, int status,
                                   String errorKey, String detailKey, Messages messages, LocaleResolver localeResolver)
            throws IOException {
        Locale locale = localeResolver.resolveLocale(request);
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("{\"status\":" + status
                + ",\"error\":\"" + escape(messages.get(errorKey, locale))
                + "\",\"message\":\"" + escape(messages.get(detailKey, locale)) + "\"}");
    }

    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    // Used when seeding the staff row and when checking passwords at login
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // UserDetailsService is DatabaseUserDetailsService — loads AppUser rows from PostgreSQL
}
