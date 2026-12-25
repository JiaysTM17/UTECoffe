package com.utecoffe;

import com.utecoffe.config.DatabaseConfig;
import com.utecoffe.config.ResilientDatasourceEnvironmentPostProcessor;
import com.zaxxer.hikari.HikariDataSource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class ResilientDatasourcePostProcessorTest {

    @Test
    void testConvertsRenderPostgresUriToJdbcFormat() {
        String raw = "postgres://utecoffe_admin:secret@dpg-demo-host:5432/utecoffe_db?sslmode=require";
        String jdbc = ResilientDatasourceEnvironmentPostProcessor.toJdbcPostgresUrl(raw);
        assertEquals("jdbc:postgresql://dpg-demo-host:5432/utecoffe_db?sslmode=require", jdbc);

        var hp = ResilientDatasourceEnvironmentPostProcessor.extractHostPort(jdbc, 5432);
        assertNotNull(hp);
        assertEquals("dpg-demo-host", hp.host());
        assertEquals(5432, hp.port());
    }

    @Test
    void testFallsBackToH2PostgreSqlModeWhenProdPostgresUnreachable() {
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("prod");
        env.setProperty("DB_URL", "jdbc:postgresql://nonexistent-expired-db.invalid:5432/utecoffe_db");

        ResilientDatasourceEnvironmentPostProcessor processor = new ResilientDatasourceEnvironmentPostProcessor();
        processor.postProcessEnvironment(env, new SpringApplication());

        assertEquals("org.h2.Driver", env.getProperty("spring.datasource.driver-class-name"));
        assertTrue(env.getProperty("spring.datasource.url", "").startsWith("jdbc:h2:"));
        assertTrue(env.getProperty("spring.datasource.url", "").contains("MODE=PostgreSQL"));
        assertEquals("org.hibernate.dialect.H2Dialect", env.getProperty("spring.jpa.properties.hibernate.dialect"));
    }

    @Test
    void testSkipsOverrideUnderTestProfile() {
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("test");
        env.setProperty("spring.datasource.url", "jdbc:h2:mem:test");

        ResilientDatasourceEnvironmentPostProcessor processor = new ResilientDatasourceEnvironmentPostProcessor();
        processor.postProcessEnvironment(env, new SpringApplication());

        assertEquals("jdbc:h2:mem:test", env.getProperty("spring.datasource.url"));
    }

    @Test
    void testDatabaseConfigHonorsH2FallbackWithoutPostgresDriverConflict() throws Exception {
        DatabaseConfig dbConfig = new DatabaseConfig();
        ReflectionTestUtils.setField(dbConfig, "driverClassName", "org.h2.Driver");
        ReflectionTestUtils.setField(dbConfig, "datasourceUrl", "jdbc:h2:mem:test_resilient;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE");
        ReflectionTestUtils.setField(dbConfig, "datasourceUsername", "sa");
        ReflectionTestUtils.setField(dbConfig, "datasourcePassword", "");

        try (HikariDataSource ds = (HikariDataSource) dbConfig.dataSource()) {
            assertEquals("org.h2.Driver", ds.getDriverClassName());
            assertTrue(ds.getJdbcUrl().startsWith("jdbc:h2:mem:test_resilient"));
        }
    }
}
