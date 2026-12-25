package com.utecoffe.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;

/**
 * Validates critical runtime environment configuration on startup (without exposing secret values).
 */
@Component
@Profile("!test")
public class StartupConfigValidator implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(StartupConfigValidator.class);
    private static final String DEFAULT_FALLBACK_JWT = "UtecoffeSecretKeyForJwtAuthenticationTokenGeneration2026SecureKey";

    private final Environment environment;

    @Autowired(required = false)
    private DataSource dataSource;

    @Value("${server.port:8080}")
    private int serverPort;

    @Value("${jwt.secret:}")
    private String jwtSecret;

    @Value("${cloudinary.api-key:your_api_key}")
    private String cloudinaryApiKey;

    @Value("${spring.mail.password:your_app_password}")
    private String mailPassword;

    public StartupConfigValidator(Environment environment) {
        this.environment = environment;
    }

    @Override
    public void run(ApplicationArguments args) {
        boolean isProd = environment.acceptsProfiles(Profiles.of("prod"));
        if (serverPort <= 0 || serverPort > 65535) {
            throw new IllegalStateException("Invalid server.port configured: " + serverPort);
        }

        if (jwtSecret == null || jwtSecret.length() < 32 || DEFAULT_FALLBACK_JWT.equals(jwtSecret)) {
            if (isProd) {
                log.warn("[CONFIG AUDIT] Production profile active with default or short JWT secret (<32 chars); set JWT_SECRET env var.");
            } else {
                log.info("[CONFIG AUDIT] Using development JWT secret configuration.");
            }
        }

        if ("your_api_key".equals(cloudinaryApiKey)) {
            log.info("[CONFIG AUDIT] Cloudinary API key uses placeholder; remote image upload disabled until configured.");
        }
        if ("your_app_password".equals(mailPassword)) {
            log.info("[CONFIG AUDIT] SMTP password uses placeholder; receipt email dispatch stays best-effort.");
        }

        if (dataSource != null) {
            try (Connection conn = dataSource.getConnection()) {
                log.info("[CONFIG AUDIT] Startup datasource check OK (db={})",
                        conn.getMetaData().getDatabaseProductName());
            } catch (Exception ex) {
                log.warn("[CONFIG AUDIT] Startup datasource connectivity check failed: {}", ex.getMessage());
            }
        }
    }
}
