package com.kukdookoo.task;

/** Named task lists offered by {@code GET /tasks?view=}. */
public enum TaskView {
    ALL,
    INBOX,
    TODAY,
    TOMORROW,
    UPCOMING,
    OVERDUE,
    COMPLETED,
    ATTENTION,
    /** ATTENTION without overdue and carried-forward tasks, for the dashboard, which lists those already. */
    ATTENTION_OTHER
}
