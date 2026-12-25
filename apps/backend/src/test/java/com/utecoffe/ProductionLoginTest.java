package com.utecoffe;

import com.utecoffe.security.LoginPolicy;
import com.utecoffe.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import static org.junit.jupiter.api.Assertions.*;

class ProductionLoginTest {
    private LoginPolicy policy(String... profiles) {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles(profiles);
        return new LoginPolicy(environment);
    }

    @Test
    void demoFixturesRequireLocalAndNeverProduction() {
        assertFalse(policy().demoEnabled());
        assertTrue(policy("local").demoEnabled());
        assertFalse(policy("prod").demoEnabled());
        assertFalse(policy("prod", "local").demoEnabled());
    }

    @Test
    void existingDemoHashIsRejectedInProductionButOtherPasswordsStillWork() {
        var bcrypt = new BCryptPasswordEncoder(4);
        var demoHash = bcrypt.encode(LoginPolicy.DEMO_PASSWORD);
        var config = new SecurityConfig();
        var prod = config.passwordEncoder(policy("prod"));
        assertFalse(prod.matches(LoginPolicy.DEMO_PASSWORD, demoHash));
        assertTrue(config.passwordEncoder(policy("local")).matches(LoginPolicy.DEMO_PASSWORD, demoHash));
        var value = java.util.UUID.randomUUID().toString();
        var hash = bcrypt.encode(value);
        assertTrue(prod.matches(value, hash));
        assertFalse(prod.matches(value + "x", hash));
    }
}
