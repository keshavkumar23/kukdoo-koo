package com.kukdookoo.task;

import com.kukdookoo.category.Category;
import com.kukdookoo.common.persistence.AuditedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.UUID;

/**
 * A task or Inbox item. The local schedule (date, optional time, timezone) is the source of truth;
 * {@code dueAt} is derived from it and only exists when there is a time.
 */
@Entity
@Table(name = "tasks")
public class Task extends AuditedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, updatable = false, length = 36)
    private String publicId;

    @Column(name = "user_id", nullable = false, updatable = false)
    private long userId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    @Column(nullable = false, length = 500)
    private String title;

    @Lob
    private String description;

    @Lob
    private String notes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TaskStatus status;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private Priority priority;

    @Column(name = "scheduled_date")
    private LocalDate scheduledDate;

    /** HH:mm, or null for a date-only task. */
    @Column(name = "scheduled_time", length = 5)
    private String scheduledTime;

    @Column(nullable = false, length = 64)
    private String timezone;

    @Column(name = "due_at_utc")
    private Instant dueAt;

    @Column(name = "reschedule_count", nullable = false)
    private int rescheduleCount;

    @Column(name = "postpone_count", nullable = false)
    private int postponeCount;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Column(name = "resolution_reason", length = 1000)
    private String resolutionReason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 20)
    private TaskSource source;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @Version
    private int version;

    protected Task() {}

    public Task(UUID publicId, long userId, TaskStatus status, String title, Priority priority,
            TaskSource source, ZoneId zone) {
        this.publicId = publicId.toString();
        this.userId = userId;
        this.status = status;
        this.title = title;
        this.priority = priority;
        this.source = source;
        this.timezone = zone.getId();
    }

    /** Sets the schedule in the given timezone and re-derives the due instant. */
    public void schedule(LocalDate date, String time, ZoneId zone) {
        if (date == null && time != null) {
            throw new IllegalArgumentException("A time needs a date.");
        }
        this.scheduledDate = date;
        this.scheduledTime = time;
        this.timezone = zone.getId();
        this.dueAt = time == null ? null : date.atTime(LocalTime.parse(time)).atZone(zone).toInstant();
    }

    public void countReschedule(boolean postponed) {
        rescheduleCount++;
        if (postponed) {
            postponeCount++;
        }
    }

    /** Moves the task to a closed status. */
    public void resolve(TaskStatus closed, Instant at, String reason) {
        this.status = closed;
        this.resolvedAt = at;
        this.completedAt = closed == TaskStatus.COMPLETED ? at : null;
        this.resolutionReason = reason;
    }

    public void reopen() {
        this.status = TaskStatus.PENDING;
        this.resolvedAt = null;
        this.completedAt = null;
        this.resolutionReason = null;
    }

    public void markDeleted(Instant at) {
        this.deletedAt = at;
    }

    public void setTitle(String title) { this.title = title; }
    public void setDescription(String description) { this.description = description; }
    public void setNotes(String notes) { this.notes = notes; }
    public void setPriority(Priority priority) { this.priority = priority; }
    public void setCategory(Category category) { this.category = category; }

    public Long getId() { return id; }
    public String getPublicId() { return publicId; }
    public long getUserId() { return userId; }
    public Category getCategory() { return category; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getNotes() { return notes; }
    public TaskStatus getStatus() { return status; }
    public Priority getPriority() { return priority; }
    public LocalDate getScheduledDate() { return scheduledDate; }
    public String getScheduledTime() { return scheduledTime; }
    public String getTimezone() { return timezone; }
    public Instant getDueAt() { return dueAt; }
    public int getRescheduleCount() { return rescheduleCount; }
    public int getPostponeCount() { return postponeCount; }
    public Instant getCompletedAt() { return completedAt; }
    public Instant getResolvedAt() { return resolvedAt; }
    public String getResolutionReason() { return resolutionReason; }
    public TaskSource getSource() { return source; }
    public Instant getDeletedAt() { return deletedAt; }
    public int getVersion() { return version; }
}
