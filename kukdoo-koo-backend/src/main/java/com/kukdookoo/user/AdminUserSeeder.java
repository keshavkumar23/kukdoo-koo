package com.kukdookoo.user;

import com.kukdookoo.config.KukdooProperties;
import com.kukdookoo.preferences.UserPreferences;
import com.kukdookoo.preferences.UserPreferencesRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/** Creates the single account (from KUKDOO_ADMIN_* env vars) on first start. Never overwrites an existing one. */
@Component
public class AdminUserSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminUserSeeder.class);

    private final UserRepository users;
    private final UserPreferencesRepository preferences;
    private final PasswordEncoder passwordEncoder;
    private final KukdooProperties props;

    public AdminUserSeeder(
            UserRepository users,
            UserPreferencesRepository preferences,
            PasswordEncoder passwordEncoder,
            KukdooProperties props) {
        this.users = users;
        this.preferences = preferences;
        this.passwordEncoder = passwordEncoder;
        this.props = props;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.count() > 0) {
            return;
        }
        var admin = props.admin();
        if (!StringUtils.hasText(admin.username()) || !StringUtils.hasText(admin.password())) {
            throw new IllegalStateException(
                    "No user exists yet: set KUKDOO_ADMIN_USERNAME and KUKDOO_ADMIN_PASSWORD (see .env.example)");
        }
        var user = users.save(new User(admin.username(), passwordEncoder.encode(admin.password()), admin.displayName()));
        preferences.save(new UserPreferences(user, props.defaultTimezone()));
        log.info("Created kukdoo-koo user '{}'", user.getUsername());
    }
}
