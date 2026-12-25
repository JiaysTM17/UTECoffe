package com.utecoffe.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.Profiles;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Normalizes PostgreSQL URLs (including Render postgres:// connection strings) and falls back
 * gracefully to H2 PostgreSQL-compatibility mode when an external free PostgreSQL instance
 * is suspended/expired or unreachable, preventing infinite startup crash loops in production
 * while preserving the active Spring profile (e.g. prod LoginPolicy enforcement).
 */
public class ResilientDatasourceEnvironmentPostProcessor implements EnvironmentPostProcessor {

    private static final Logger log = LoggerFactory.getLogger(ResilientDatasourceEnvironmentPostProcessor.class);
    private static final String PROPERTY_SOURCE_NAME = "utecoffeResilientDatasource";
    private static final int TCP_PROBE_TIMEOUT_MS = 2500;

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        if (environment.acceptsProfiles(Profiles.of("test | local"))) {
            return;
        }

        String directHost = firstNonBlank(environment.getProperty("DB_HOST"));
        String rawUrl = firstNonBlank(
                environment.getProperty("DB_URL"),
                environment.getProperty("DATABASE_URL"),
                environment.getProperty("spring.datasource.url")
        );
        if ((rawUrl == null || rawUrl.isBlank()) && directHost != null) {
            String port = firstNonBlank(environment.getProperty("DB_PORT"), "5432");
            String dbName = firstNonBlank(environment.getProperty("DB_NAME"), "utecoffe_db");
            rawUrl = "jdbc:postgresql://" + directHost + ":" + port + "/" + dbName;
        }

        String normalizedJdbc = toJdbcPostgresUrl(rawUrl);
        if (normalizedJdbc != null && normalizedJdbc.startsWith("jdbc:h2:")) {
            applyH2Properties(environment, normalizedJdbc);
            return;
        }

        boolean fallbackEnabled = !"false".equalsIgnoreCase(environment.getProperty("DB_FALLBACK_H2", "true"));
        if (normalizedJdbc != null && normalizedJdbc.startsWith("jdbc:postgresql://")) {
            HostPort hp = extractHostPort(normalizedJdbc, 5432);
            if (hp != null && isTcpReachable(hp.host(), hp.port(), TCP_PROBE_TIMEOUT_MS)) {
                Map<String, Object> pgProps = new LinkedHashMap<>();
                pgProps.put("spring.datasource.url", normalizedJdbc);
                environment.getPropertySources().addFirst(new MapPropertySource(PROPERTY_SOURCE_NAME, pgProps));
                return;
            }
            if (!fallbackEnabled) {
                return;
            }
            log.warn("[UTECoffe] External PostgreSQL ({}:{}) is unreachable or suspended; activating embedded H2 PostgreSQL-mode fallback.",
                    hp != null ? hp.host() : "unknown", hp != null ? hp.port() : 5432);
            applyH2Properties(environment, resolveFallbackH2Url());
        } else if (rawUrl == null || rawUrl.isBlank()) {
            if (fallbackEnabled) {
                log.warn("[UTECoffe] No DB_URL/DATABASE_URL configured; activating embedded H2 PostgreSQL-mode fallback.");
                applyH2Properties(environment, resolveFallbackH2Url());
            }
        }
    }

    public static String toJdbcPostgresUrl(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.startsWith("jdbc:")) {
            return trimmed;
        }
        if (trimmed.startsWith("postgres://") || trimmed.startsWith("postgresql://")) {
            try {
                URI uri = URI.create(trimmed);
                String host = uri.getHost();
                int port = uri.getPort() > 0 ? uri.getPort() : 5432;
                String path = uri.getPath() != null ? uri.getPath() : "/utecoffe_db";
                String query = (uri.getQuery() != null && !uri.getQuery().isBlank()) ? "?" + uri.getQuery() : "";
                if (host != null && !host.isBlank()) {
                    return "jdbc:postgresql://" + host + ":" + port + path + query;
                }
            } catch (Exception ignored) {
                return trimmed;
            }
        }
        return trimmed;
    }

    public static HostPort extractHostPort(String jdbcUrl, int defaultPort) {
        try {
            String withoutJdbc = jdbcUrl.startsWith("jdbc:") ? jdbcUrl.substring(5) : jdbcUrl;
            URI uri = URI.create(withoutJdbc);
            if (uri.getHost() == null || uri.getHost().isBlank()) {
                return null;
            }
            return new HostPort(uri.getHost(), uri.getPort() > 0 ? uri.getPort() : defaultPort);
        } catch (Exception e) {
            return null;
        }
    }

    static boolean isTcpReachable(String host, int port, int timeoutMs) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), timeoutMs);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private static String resolveFallbackH2Url() {
        java.io.File writableDir = new java.io.File("/app/tomcat-work");
        if (writableDir.isDirectory() && writableDir.canWrite()) {
            return "jdbc:h2:file:/app/tomcat-work/utecoffe_prod;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE";
        }
        return "jdbc:h2:mem:utecoffe_prod;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE";
    }

    private static void applyH2Properties(ConfigurableEnvironment env, String h2Url) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("spring.datasource.url", h2Url);
        map.put("spring.datasource.driver-class-name", "org.h2.Driver");
        map.put("spring.datasource.username", "sa");
        map.put("spring.datasource.password", "");
        map.put("spring.jpa.properties.hibernate.dialect", "org.hibernate.dialect.H2Dialect");
        env.getPropertySources().addFirst(new MapPropertySource(PROPERTY_SOURCE_NAME, map));
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v.trim();
            }
        }
        return null;
    }

    public record HostPort(String host, int port) {}
}
