package com.kukdookoo.history;

import com.kukdookoo.task.Task;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

/** One append-only entry in a task's activity log. */
@Entity
@Table(name = "task_history")
public class TaskHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "task_id", nullable = false)
    private long taskId;

    @Column(name = "user_id", nullable = false)
    private long userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 30)
    private TaskEvent eventType;

    @Column(name = "old_scheduled_date")
    private LocalDate oldScheduledDate;

    @Column(name = "old_scheduled_time", length = 5)
    private String oldScheduledTime;

    @Column(name = "new_scheduled_date")
    private LocalDate newScheduledDate;

    @Column(name = "new_scheduled_time", length = 5)
    private String newScheduledTime;

    @Column(length = 1000)
    private String reason;

    @Lob
    @Column(name = "changes_json")
    private String changesJson;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected TaskHistory() {}

    private TaskHistory(Task task, TaskEvent type, Instant at, String reason) {
        this.taskId = task.getId();
        this.userId = task.getUserId();
        this.eventType = type;
        this.occurredAt = at;
        this.reason = reason;
    }

    public static TaskHistory event(Task task, TaskEvent type, Instant at, String reason) {
        return new TaskHistory(task, type, at, reason);
    }

    /** @param fields names of our own fields, never user input, so they need no JSON escaping */
    public static TaskHistory updated(Task task, Instant at, List<String> fields) {
        var h = new TaskHistory(task, TaskEvent.UPDATED, at, null);
        h.changesJson = fields.stream().map(f -> "\"" + f + "\"").collect(Collectors.joining(",", "{\"fields\":[", "]}"));
        return h;
    }

    public static TaskHistory scheduleChange(
            Task task, TaskEvent type, Instant at, LocalDate oldDate, String oldTime, String reason) {
        var h = new TaskHistory(task, type, at, reason);
        h.oldScheduledDate = oldDate;
        h.oldScheduledTime = oldTime;
        h.newScheduledDate = task.getScheduledDate();
        h.newScheduledTime = task.getScheduledTime();
        return h;
    }

    public TaskEvent getEventType() { return eventType; }
    public LocalDate getOldScheduledDate() { return oldScheduledDate; }
    public String getOldScheduledTime() { return oldScheduledTime; }
    public LocalDate getNewScheduledDate() { return newScheduledDate; }
    public String getNewScheduledTime() { return newScheduledTime; }
    public String getReason() { return reason; }
    public String getChangesJson() { return changesJson; }
    public Instant getOccurredAt() { return occurredAt; }
}
