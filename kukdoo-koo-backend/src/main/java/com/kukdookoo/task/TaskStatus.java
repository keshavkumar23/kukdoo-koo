package com.kukdookoo.task;

/** Stored lifecycle state. "Overdue" and "carried forward" are derived, see {@link TaskRules}. */
public enum TaskStatus {
    INBOX,
    PENDING,
    COMPLETED,
    NOT_REQUIRED,
    CANCELLED;

    public boolean isOpen() {
        return this == INBOX || this == PENDING;
    }
}
