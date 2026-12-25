package com.bookshelf.bookshelfapi.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

// Runs before Spring Security so rejected requests are logged too.
// Only the method, path, status and duration are logged; headers, query strings and bodies are not.
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestLoggingFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RequestLoggingFilter.class);
    private static final String REQUEST_ID_HEADER = "X-Request-Id";
    private static final Pattern SAFE_REQUEST_ID = Pattern.compile("[A-Za-z0-9._-]{1,64}");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String requestId = request.getHeader(REQUEST_ID_HEADER);
        if (requestId == null || !SAFE_REQUEST_ID.matcher(requestId).matches()) {
            requestId = UUID.randomUUID().toString().substring(0, 8);
        }
        MDC.put(LogSupport.REQUEST_ID, requestId);
        MDC.put(LogSupport.USER, "anonymous");
        response.setHeader(REQUEST_ID_HEADER, requestId);

        long started = System.currentTimeMillis();
        String method = LogSupport.safe(request.getMethod());
        String path = LogSupport.safe(request.getRequestURI());
        try {
            chain.doFilter(request, response);
        } finally {
            long elapsed = System.currentTimeMillis() - started;
            int status = response.getStatus();
            if (path.startsWith("/api/")) {
                if (status >= 500) {
                    log.error("{} {} -> {} ({} ms)", method, path, status, elapsed);
                } else if (status >= 400) {
                    log.warn("{} {} -> {} ({} ms)", method, path, status, elapsed);
                } else {
                    log.info("{} {} -> {} ({} ms)", method, path, status, elapsed);
                }
            } else {
                log.debug("{} {} -> {} ({} ms)", method, path, status, elapsed);
            }
            MDC.remove(LogSupport.REQUEST_ID);
            MDC.remove(LogSupport.USER);
        }
    }
}
