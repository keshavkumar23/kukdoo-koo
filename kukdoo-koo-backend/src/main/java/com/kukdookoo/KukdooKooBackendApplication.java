package com.kukdookoo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class KukdooKooBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(KukdooKooBackendApplication.class, args);
    }
}
