package com.kukdookoo.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

class KukdooPropertiesTests {

    @Test
    void corsOriginsAreTrimmedAndBlanksDropped() {
        var security = new KukdooProperties.Security("k", 30, Arrays.asList(" http://a.test ", "", "  "));
        assertThat(security.corsAllowedOrigins()).containsExactly("http://a.test");
    }

    @Test
    void missingCorsOriginsBecomeEmptyList() {
        assertThat(new KukdooProperties.Security("k", 30, null).corsAllowedOrigins()).isEmpty();
    }
}
