package com.kukdookoo.task;

import com.kukdookoo.preferences.DateOnlyPolicy;
import com.kukdookoo.preferences.UserPreferences;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/** "Now" plus the preferences that decide what overdue, today and so on mean for one user. */
public record TaskContext(
        Instant now, ZoneId zone, DateOnlyPolicy dateOnlyPolicy, int postponeThreshold, Priority defaultPriority) {

    public static TaskContext of(UserPreferences prefs, Instant now) {
        return new TaskContext(now, ZoneId.of(prefs.getTimezone()), prefs.getDateOnlyPolicy(),
                prefs.getPostponeThreshold(), prefs.getDefaultPriority());
    }

    public LocalDate today() {
        return LocalDate.ofInstant(now, zone);
    }
}
