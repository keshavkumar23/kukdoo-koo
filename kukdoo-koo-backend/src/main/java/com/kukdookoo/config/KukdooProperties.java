package com.kukdookoo.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Application settings under the {@code kukdoo.*} prefix (see application.yml and ../.env.example). */
@ConfigurationProperties("kukdoo")
public record KukdooProperties(String defaultTimezone, Admin admin, Security security) {

    public record Admin(String username, String password, String displayName) {}

    public record Security(String rememberMeKey, int rememberMeDays, List<String> corsAllowedOrigins) {
        public Security {
            corsAllowedOrigins = corsAllowedOrigins == null
                    ? List.of()
                    : corsAllowedOrigins.stream().map(String::trim).filter(s -> !s.isEmpty()).toList();
        }
    }
}
