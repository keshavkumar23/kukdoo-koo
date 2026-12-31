package com.kukdookoo;

import org.springframework.boot.SpringApplication;

/** Runs the backend against a throwaway Oracle container: ./mvnw spring-boot:test-run */
public class TestKukdooKooBackendApplication {

    public static void main(String[] args) {
        SpringApplication.from(KukdooKooBackendApplication::main)
                .with(TestcontainersConfiguration.class)
                .run(args);
    }
}
