package com.kukdookoo.task;

import com.kukdookoo.category.Category;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;

/** Request and response bodies of the task API. */
public final class TaskDtos {

    static final String TIME = "([01][0-9]|2[0-3]):[0-5][0-9]";
    static final String TIME_MESSAGE = "must be a 24-hour time like 15:30";
    static final int MAX_TEXT = 20_000;

    private TaskDtos() {}

    public record CreateTask(
            UUID id,
            @NotBlank @Size(max = 500) String title,
            @Size(max = MAX_TEXT) String description,
            @Size(max = MAX_TEXT) String notes,
            Priority priority,
            UUID categoryId,
            LocalDate scheduledDate,
            @Pattern(regexp = TIME, message = TIME_MESSAGE) String scheduledTime) {}

    /**
     * Partial update. A field left out of the JSON stays null here and is not touched; a field sent as
     * JSON null arrives as an empty Optional and clears the value. Needs setters (not a record) for that.
     */
    public static class UpdateTask {
        private Optional<@Size(max = 500) String> title;
        private Optional<@Size(max = MAX_TEXT) String> description;
        private Optional<@Size(max = MAX_TEXT) String> notes;
        private Optional<Priority> priority;
        private Optional<UUID> categoryId;
        private Optional<LocalDate> scheduledDate;
        private Optional<@Pattern(regexp = TIME, message = TIME_MESSAGE) String> scheduledTime;

        public Optional<String> getTitle() { return title; }
        public void setTitle(Optional<String> v) { title = v; }
        public Optional<String> getDescription() { return description; }
        public void setDescription(Optional<String> v) { description = v; }
        public Optional<String> getNotes() { return notes; }
        public void setNotes(Optional<String> v) { notes = v; }
        public Optional<Priority> getPriority() { return priority; }
        public void setPriority(Optional<Priority> v) { priority = v; }
        public Optional<UUID> getCategoryId() { return categoryId; }
        public void setCategoryId(Optional<UUID> v) { categoryId = v; }
        public Optional<LocalDate> getScheduledDate() { return scheduledDate; }
        public void setScheduledDate(Optional<LocalDate> v) { scheduledDate = v; }
        public Optional<String> getScheduledTime() { return scheduledTime; }
        public void setScheduledTime(Optional<String> v) { scheduledTime = v; }
    }

    public record Reschedule(
            @NotNull LocalDate date,
            @Pattern(regexp = TIME, message = TIME_MESSAGE) String time,
            @Size(max = 1000) String reason) {}

    public record Reason(@Size(max = 1000) String reason) {}

    public record CategoryRef(String id, String name, String color) {
        static CategoryRef of(Category c) {
            return c == null ? null : new CategoryRef(c.getPublicId(), c.getName(), c.getColor());
        }
    }

    public record TaskDto(
            String id, String title, String description, String notes, TaskStatus status, Priority priority,
            CategoryRef category, LocalDate scheduledDate, String scheduledTime, String timezone, Instant dueAt,
            boolean overdue, boolean carriedForward, boolean repeatedlyPostponed,
            int rescheduleCount, int postponeCount, Instant completedAt, Instant resolvedAt, String resolutionReason,
            TaskSource source, int version, Instant createdAt, Instant updatedAt) {

        public static TaskDto of(Task t, TaskContext ctx) {
            return new TaskDto(t.getPublicId(), t.getTitle(), t.getDescription(), t.getNotes(), t.getStatus(),
                    t.getPriority(), CategoryRef.of(t.getCategory()), t.getScheduledDate(), t.getScheduledTime(),
                    t.getTimezone(), t.getDueAt(), TaskRules.isOverdue(t, ctx), TaskRules.isCarriedForward(t, ctx),
                    TaskRules.isRepeatedlyPostponed(t, ctx), t.getRescheduleCount(), t.getPostponeCount(),
                    t.getCompletedAt(), t.getResolvedAt(), t.getResolutionReason(), t.getSource(), t.getVersion(),
                    t.getCreatedAt(), t.getUpdatedAt());
        }
    }

    public record TaskPage(List<TaskDto> items, int page, int size, long totalItems) {
        static TaskPage of(Page<Task> page, TaskContext ctx) {
            return new TaskPage(page.map(t -> TaskDto.of(t, ctx)).getContent(),
                    page.getNumber(), page.getSize(), page.getTotalElements());
        }
    }
}
