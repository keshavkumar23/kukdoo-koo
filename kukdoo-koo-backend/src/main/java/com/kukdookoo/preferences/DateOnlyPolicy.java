package com.kukdookoo.preferences;

/** What happens to a date-only (no time) task once its day has passed. */
public enum DateOnlyPolicy {
    /** Shown as "carried forward" in Today; never overdue. Default. */
    CARRY_FORWARD,
    /** Becomes overdue after the end of its scheduled day. */
    END_OF_DAY
}
