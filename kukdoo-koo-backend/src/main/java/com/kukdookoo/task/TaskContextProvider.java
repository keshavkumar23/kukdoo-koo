package com.kukdookoo.task;

import com.kukdookoo.common.error.NotFoundException;
import com.kukdookoo.preferences.UserPreferencesRepository;
import java.time.Clock;
import org.springframework.stereotype.Component;

@Component
public class TaskContextProvider {

    private final UserPreferencesRepository preferences;
    private final Clock clock;

    public TaskContextProvider(UserPreferencesRepository preferences, Clock clock) {
        this.preferences = preferences;
        this.clock = clock;
    }

    public TaskContext forUser(long userId) {
        return preferences.findById(userId)
                .map(prefs -> TaskContext.of(prefs, clock.instant()))
                .orElseThrow(() -> new NotFoundException("Preferences not found"));
    }
}
