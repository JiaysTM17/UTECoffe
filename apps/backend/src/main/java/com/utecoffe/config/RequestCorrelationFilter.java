package com.utecoffe.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.net.URI;
import java.util.UUID;

/**
 * Attaches an X-Request-Id correlation token to MDC logs and HTTP responses,
 * preserves proxy domain across reverse-proxy redirects via relative Location paths,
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

        HttpServletResponse wrappedResponse = new RelativeRedirectResponseWrapper(request, response);
        try {
            filterChain.doFilter(request, wrappedResponse);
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

    public static String toRelativeInternalRedirect(String location, String serverName) {
        if (location == null || location.isBlank()) {
            return location;
        }
        String trimmed = location.trim();
        if (trimmed.startsWith("/")) {
            return trimmed;
        }
        try {
            URI uri = URI.create(trimmed);
            String host = uri.getHost();
            if (host != null && (host.equalsIgnoreCase(serverName) || host.toLowerCase().endsWith(".onrender.com"))) {
                String path = (uri.getRawPath() != null && !uri.getRawPath().isEmpty()) ? uri.getRawPath() : "/";
                String query = (uri.getRawQuery() != null && !uri.getRawQuery().isEmpty()) ? "?" + uri.getRawQuery() : "";
                String frag = (uri.getRawFragment() != null && !uri.getRawFragment().isEmpty()) ? "#" + uri.getRawFragment() : "";
                return path + query + frag;
            }
        } catch (Exception ignored) {
            return location;
        }
        return location;
    }

    private static final class RelativeRedirectResponseWrapper extends HttpServletResponseWrapper {
        private final HttpServletRequest request;

        RelativeRedirectResponseWrapper(HttpServletRequest request, HttpServletResponse response) {
            super(response);
            this.request = request;
        }

        @Override
        public void sendRedirect(String location) throws IOException {
            String resolved = toRelativeInternalRedirect(location, request.getServerName());
            if (resolved != null && resolved.startsWith("/")) {
                resetBuffer();
                setStatus(SC_FOUND);
                super.setHeader("Location", resolved);
                return;
            }
            super.sendRedirect(location);
        }

        @Override
        public void setHeader(String name, String value) {
            if ("Location".equalsIgnoreCase(name)) {
                value = toRelativeInternalRedirect(value, request.getServerName());
            }
            super.setHeader(name, value);
        }

        @Override
        public void addHeader(String name, String value) {
            if ("Location".equalsIgnoreCase(name)) {
                value = toRelativeInternalRedirect(value, request.getServerName());
            }
            super.addHeader(name, value);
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
