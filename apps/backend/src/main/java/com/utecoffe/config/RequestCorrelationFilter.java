package com.utecoffe.config;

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

/**
 * Attaches an X-Request-Id correlation token to MDC logs and HTTP responses
 * and logs server errors cleanly without exposing credentials or PII.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestCorrelationFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RequestCorrelationFilter.class);
    public static final String REQUEST_ID_HEADER = "X-Request-Id";
    public static final String MDC_KEY = "requestId";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String reqId = sanitizeRequestId(request.getHeader(REQUEST_ID_HEADER));
        if (reqId == null) {
            reqId = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        }

        long startMs = System.currentTimeMillis();
        MDC.put(MDC_KEY, reqId);
        response.setHeader(REQUEST_ID_HEADER, reqId);

        try {
            filterChain.doFilter(request, response);
        } finally {
            int status = response.getStatus();
            long elapsed = System.currentTimeMillis() - startMs;
            if (status >= 500) {
                log.warn("[reqId={}] {} {} -> HTTP {} ({} ms)",
                        reqId, request.getMethod(), request.getRequestURI(), status, elapsed);
            }
            MDC.remove(MDC_KEY);
        }
    }

    public static String sanitizeRequestId(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String cleaned = raw.trim().replaceAll("[^A-Za-z0-9\\-_]", "");
        if (cleaned.isEmpty()) {
            return null;
        }
        return cleaned.length() > 36 ? cleaned.substring(0, 36) : cleaned;
    }
}
