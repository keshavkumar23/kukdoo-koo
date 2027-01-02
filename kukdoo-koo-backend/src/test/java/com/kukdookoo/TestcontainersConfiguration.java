package com.kukdookoo;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.testcontainers.oracle.OracleContainer;
import org.testcontainers.utility.DockerImageName;

/** Real Oracle Free for integration tests (same image as compose.yaml). */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    public static final String ORACLE_IMAGE = "gvenzl/oracle-free:23-slim-faststart";

    @Bean
    @ServiceConnection
    OracleContainer oracleFreeContainer() {
        return new OracleContainer(DockerImageName.parse(ORACLE_IMAGE)).withReuse(false);
    }

    /** Real time unless a test sets it. Lives here so every integration test shares one context. */
    @Bean
    @Primary
    MutableClock testClock() {
        return new MutableClock();
    }
}
