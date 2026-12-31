package com.kukdookoo;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

/**
 * Full-context test against Oracle Free in a container. Every integration test uses exactly this
 * annotation so Spring reuses one context (and one container) for the whole run.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = {
    "kukdoo.admin.username=" + IntegrationTest.USERNAME,
    "kukdoo.admin.password=" + IntegrationTest.PASSWORD,
    "kukdoo.admin.display-name=Test User",
    "kukdoo.security.remember-me-key=test-remember-me-key-0123456789abcdef",
    "kukdoo.security.cors-allowed-origins="
})
public @interface IntegrationTest {
    String USERNAME = "tester";
    String PASSWORD = "correct-horse-battery";
}
