package com.kukdookoo;

import static org.assertj.core.api.Assertions.assertThat;

import com.kukdookoo.preferences.DateOnlyPolicy;
import com.kukdookoo.preferences.UserPreferencesRepository;
import com.kukdookoo.task.Priority;
import com.kukdookoo.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Context starts, Flyway applies V1 and Hibernate validates the mapped entities against it. */
@IntegrationTest
class KukdooKooBackendApplicationTests {

    @Autowired UserRepository users;
    @Autowired UserPreferencesRepository preferences;
    @Autowired PasswordEncoder passwordEncoder;

    @Test
    void seedsExactlyOneUserWithHashedPasswordAndDefaultPreferences() {
        assertThat(users.count()).isEqualTo(1);
        var user = users.findByUsername(IntegrationTest.USERNAME).orElseThrow();
        assertThat(user.getPasswordHash()).startsWith("{bcrypt}").doesNotContain(IntegrationTest.PASSWORD);
        assertThat(passwordEncoder.matches(IntegrationTest.PASSWORD, user.getPasswordHash())).isTrue();
        assertThat(user.getCreatedAt()).isNotNull();

        var prefs = preferences.findById(user.getId()).orElseThrow();
        assertThat(prefs.getTimezone()).isEqualTo("Asia/Kolkata");
        assertThat(prefs.getBriefingTime()).isEqualTo("08:00");
        assertThat(prefs.getBriefingDays()).isEqualTo(3);
        assertThat(prefs.isBriefingEnabled()).isTrue();
        assertThat(prefs.getDefaultPriority()).isEqualTo(Priority.MEDIUM);
        assertThat(prefs.getDateOnlyPolicy()).isEqualTo(DateOnlyPolicy.CARRY_FORWARD);
        assertThat(prefs.getSpeechLanguage()).isEqualTo("en-IN");
    }
}
