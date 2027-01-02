package com.kukdookoo.task;

import com.kukdookoo.category.Category;
import com.kukdookoo.category.CategoryRepository;
import com.kukdookoo.common.error.ConflictException;
import com.kukdookoo.common.error.NotFoundException;
import com.kukdookoo.history.TaskEvent;
import com.kukdookoo.history.TaskHistory;
import com.kukdookoo.history.TaskHistoryRepository;
import com.kukdookoo.task.TaskDtos.CreateTask;
import com.kukdookoo.task.TaskDtos.Reschedule;
import com.kukdookoo.task.TaskDtos.TaskDto;
import com.kukdookoo.task.TaskDtos.UpdateTask;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Everything that changes a task. Each change also writes a history row. */
@Service
@Transactional
public class TaskService {

    private static final String COPY_SUFFIX = " (copy)";

    private final TaskRepository tasks;
    private final CategoryRepository categories;
    private final TaskHistoryRepository history;
    private final TaskContextProvider contexts;

    public TaskService(TaskRepository tasks, CategoryRepository categories, TaskHistoryRepository history,
            TaskContextProvider contexts) {
        this.tasks = tasks;
        this.categories = categories;
        this.history = history;
        this.contexts = contexts;
    }

    @Transactional(readOnly = true)
    public TaskDto get(long userId, UUID id) {
        return TaskDto.of(load(userId, id), contexts.forUser(userId));
    }

    /** Creating twice with the same client-supplied id returns the first task, so retries are safe. */
    public TaskDto create(long userId, CreateTask req) {
        var ctx = contexts.forUser(userId);
        if (req.id() != null) {
            var existing = tasks.findByPublicId(req.id().toString());
            if (existing.isPresent()) {
                var t = existing.get();
                if (t.getUserId() != userId || t.getDeletedAt() != null) {
                    throw new ConflictException("This task id has already been used.");
                }
                return TaskDto.of(t, ctx);
            }
        }
        var task = new Task(req.id() != null ? req.id() : UUID.randomUUID(), userId, TaskStatus.PENDING,
                req.title().strip(), req.priority() != null ? req.priority() : ctx.defaultPriority(),
                TaskSource.MANUAL, ctx.zone());
        task.setDescription(blankToNull(req.description()));
        task.setNotes(blankToNull(req.notes()));
        task.setCategory(category(userId, req.categoryId()));
        task.schedule(req.scheduledDate(), req.scheduledTime(), ctx.zone());
        return saveNew(task, ctx);
    }

    public TaskDto update(long userId, UUID id, Integer expectedVersion, UpdateTask req) {
        var ctx = contexts.forUser(userId);
        var task = load(userId, id);
        if (expectedVersion != null && expectedVersion != task.getVersion()) {
            throw new TaskVersionConflictException(TaskDto.of(task, ctx));
        }
        if (!task.getStatus().isOpen()) {
            throw new ConflictException("Reopen this task before editing it.");
        }

        List<String> changed = new ArrayList<>();
        if (req.getTitle() != null) {
            var title = req.getTitle().map(String::strip).filter(s -> !s.isEmpty())
                    .orElseThrow(() -> new IllegalArgumentException("A task needs a title."));
            change(changed, "title", task.getTitle(), title, task::setTitle);
        }
        if (req.getPriority() != null) {
            if (req.getPriority().isEmpty() && task.getStatus() != TaskStatus.INBOX) {
                throw new IllegalArgumentException("A task needs a priority.");
            }
            change(changed, "priority", task.getPriority(), req.getPriority().orElse(null), task::setPriority);
        }
        if (req.getDescription() != null) {
            change(changed, "description", task.getDescription(), text(req.getDescription()), task::setDescription);
        }
        if (req.getNotes() != null) {
            change(changed, "notes", task.getNotes(), text(req.getNotes()), task::setNotes);
        }
        if (req.getCategoryId() != null) {
            change(changed, "category", task.getCategory(), category(userId, req.getCategoryId().orElse(null)),
                    task::setCategory);
        }
        if (!changed.isEmpty()) {
            history.save(TaskHistory.updated(task, ctx.now(), changed));
        }

        var date = req.getScheduledDate() != null ? req.getScheduledDate().orElse(null) : task.getScheduledDate();
        var time = req.getScheduledTime() != null ? req.getScheduledTime().orElse(null) : task.getScheduledTime();
        if (date == null && req.getScheduledTime() == null) {
            time = null; // clearing the date clears the time with it
        }
        applySchedule(task, date, time, null, ctx);
        return save(task, ctx);
    }

    public TaskDto reschedule(long userId, UUID id, Reschedule req) {
        var ctx = contexts.forUser(userId);
        var task = load(userId, id);
        require(task, TaskStatus.PENDING, "Only a pending task can be rescheduled.");
        applySchedule(task, req.date(), req.time(), blankToNull(req.reason()), ctx);
        return save(task, ctx);
    }

    public TaskDto complete(long userId, UUID id) {
        return resolve(userId, id, TaskStatus.COMPLETED, null);
    }

    public TaskDto markNotRequired(long userId, UUID id, String reason) {
        return resolve(userId, id, TaskStatus.NOT_REQUIRED, reason);
    }

    public TaskDto cancel(long userId, UUID id, String reason) {
        return resolve(userId, id, TaskStatus.CANCELLED, reason);
    }

    public TaskDto reopen(long userId, UUID id) {
        var ctx = contexts.forUser(userId);
        var task = load(userId, id);
        if (task.getStatus() == TaskStatus.PENDING) {
            return TaskDto.of(task, ctx);
        }
        if (task.getStatus() == TaskStatus.INBOX) {
            throw new ConflictException("An Inbox item is already open.");
        }
        task.reopen();
        history.save(TaskHistory.event(task, TaskEvent.REOPENED, ctx.now(), null));
        return save(task, ctx);
    }

    /** Copies what the task is, not what happened to it: counters, status and history start fresh. */
    public TaskDto duplicate(long userId, UUID id) {
        var ctx = contexts.forUser(userId);
        var original = load(userId, id);
        var status = original.getStatus() == TaskStatus.INBOX ? TaskStatus.INBOX : TaskStatus.PENDING;
        var title = original.getTitle();
        title = title.substring(0, Math.min(title.length(), 500 - COPY_SUFFIX.length())) + COPY_SUFFIX;
        var copy = new Task(UUID.randomUUID(), userId, status, title, original.getPriority(), TaskSource.MANUAL,
                ctx.zone());
        copy.setDescription(original.getDescription());
        copy.setNotes(original.getNotes());
        copy.setCategory(original.getCategory());
        copy.schedule(original.getScheduledDate(), original.getScheduledTime(), ctx.zone());
        return saveNew(copy, ctx);
    }

    /** Leaves a tombstone so other devices can learn about the deletion when sync arrives (Phase 7). */
    public void delete(long userId, UUID id) {
        var ctx = contexts.forUser(userId);
        var task = load(userId, id);
        task.markDeleted(ctx.now());
        history.save(TaskHistory.event(task, TaskEvent.DELETED, ctx.now(), null));
        tasks.save(task);
    }

    private TaskDto resolve(long userId, UUID id, TaskStatus target, String reason) {
        var ctx = contexts.forUser(userId);
        var task = load(userId, id);
        if (task.getStatus() == target) {
            return TaskDto.of(task, ctx); // a double click or a retry is not an error
        }
        boolean discardingInboxItem = task.getStatus() == TaskStatus.INBOX && target == TaskStatus.CANCELLED;
        if (!discardingInboxItem) {
            require(task, TaskStatus.PENDING, "Only a pending task can be closed. Reopen it first.");
        }
        if (task.getPriority() == null) {
            task.setPriority(ctx.defaultPriority()); // the schema requires one outside the Inbox
        }
        task.resolve(target, ctx.now(), blankToNull(reason));
        history.save(TaskHistory.event(task, TaskEvent.valueOf(target.name()), ctx.now(), blankToNull(reason)));
        return save(task, ctx);
    }

    private void applySchedule(Task task, LocalDate date, String time, String reason, TaskContext ctx) {
        var oldDate = task.getScheduledDate();
        var oldTime = task.getScheduledTime();
        if (Objects.equals(oldDate, date) && Objects.equals(oldTime, time)) {
            return;
        }
        task.schedule(date, time, ctx.zone());
        var event = TaskEvent.UPDATED; // first-time scheduling or unscheduling
        if (oldDate != null && date != null) {
            boolean postponed = TaskRules.isPostponement(oldDate, oldTime, date, time);
            task.countReschedule(postponed);
            event = postponed ? TaskEvent.POSTPONED : TaskEvent.RESCHEDULED;
        }
        history.save(TaskHistory.scheduleChange(task, event, ctx.now(), oldDate, oldTime, reason));
    }

    private TaskDto saveNew(Task task, TaskContext ctx) {
        tasks.saveAndFlush(task);
        history.save(TaskHistory.event(task, TaskEvent.CREATED, ctx.now(), null));
        return TaskDto.of(task, ctx);
    }

    /** Flushes so the returned version and updatedAt are the stored ones. */
    private TaskDto save(Task task, TaskContext ctx) {
        return TaskDto.of(tasks.saveAndFlush(task), ctx);
    }

    private Task load(long userId, UUID id) {
        return tasks.findByPublicIdAndUserIdAndDeletedAtIsNull(id.toString(), userId)
                .orElseThrow(() -> new NotFoundException("Task not found"));
    }

    private Category category(long userId, UUID id) {
        return id == null ? null : categories.findByPublicIdAndUserId(id.toString(), userId)
                .orElseThrow(() -> new IllegalArgumentException("That category doesn't exist."));
    }

    private static void require(Task task, TaskStatus status, String message) {
        if (task.getStatus() != status) {
            throw new ConflictException(message);
        }
    }

    private static <T> void change(List<String> changed, String field, T from, T to, Consumer<T> setter) {
        if (!Objects.equals(from, to)) {
            setter.accept(to);
            changed.add(field);
        }
    }

    private static String text(Optional<String> value) {
        return blankToNull(value.orElse(null));
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.strip();
    }
}
