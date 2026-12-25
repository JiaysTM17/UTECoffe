package com.utecoffe.security;

import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;

@Component
public class LoginPolicy {
    // Previously published fixture. Never allow this password in production.
    public static final String DEMO_PASSWORD = "Admin@2026";
    private final boolean demo;

    public LoginPolicy(Environment environment) {
        demo = environment.acceptsProfiles(Profiles.of("local & !prod"));
    }

    public boolean demoEnabled() {
        return demo;
    }

    public boolean allows(CharSequence value) {
        return value != null && (demo || !DEMO_PASSWORD.contentEquals(value));
    }
}
