package com.kukdookoo.user;

import com.kukdookoo.common.error.NotFoundException;
import com.kukdookoo.preferences.UserPreferencesRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserProfileService {

    private final UserRepository users;
    private final UserPreferencesRepository preferences;

    public UserProfileService(UserRepository users, UserPreferencesRepository preferences) {
        this.users = users;
        this.preferences = preferences;
    }

    @Transactional(readOnly = true)
    public UserProfile getProfile(long userId) {
        var user = users.findById(userId).orElseThrow(() -> new NotFoundException("User not found"));
        var prefs = preferences.findById(userId).orElseThrow(() -> new NotFoundException("Preferences not found"));
        return new UserProfile(user.getUsername(), user.getDisplayName(), prefs.getTimezone());
    }

    public record UserProfile(String username, String displayName, String timezone) {}
}
