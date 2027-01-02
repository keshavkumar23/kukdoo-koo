package com.kukdookoo.dashboard;

import com.kukdookoo.task.TaskContext;
import com.kukdookoo.task.TaskContextProvider;
import com.kukdookoo.task.TaskDtos.TaskDto;
import com.kukdookoo.task.TaskFilter;
import com.kukdookoo.task.TaskQueryService;
import com.kukdookoo.task.TaskStatus;
import com.kukdookoo.task.TaskView;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {

    private static final int ITEMS_PER_SECTION = 5;

    private final TaskQueryService tasks;
    private final TaskContextProvider contexts;

    public DashboardService(TaskQueryService tasks, TaskContextProvider contexts) {
        this.tasks = tasks;
        this.contexts = contexts;
    }

    @Transactional(readOnly = true)
    public Dashboard load(long userId) {
        var ctx = contexts.forUser(userId); // one "now" for every section
        var overdue = section(userId, TaskView.OVERDUE, TaskFilter.NONE, ctx);
        var inbox = section(userId, TaskView.INBOX, TaskFilter.NONE, ctx);
        var completed = section(userId, TaskView.COMPLETED, TaskFilter.NONE, ctx);
        var summary = new Summary(
                tasks.countOrganised(userId),
                completed.total(),
                tasks.countByStatus(userId, TaskStatus.PENDING),
                overdue.total(),
                inbox.total());
        return new Dashboard(
                summary,
                section(userId, TaskView.TODAY, TaskFilter.NONE, ctx),
                section(userId, TaskView.TOMORROW, TaskFilter.NONE, ctx),
                // Tomorrow has its own section, so Upcoming starts the day after.
                section(userId, TaskView.UPCOMING, TaskFilter.startingFrom(ctx.today().plusDays(2)), ctx),
                overdue,
                section(userId, TaskView.ATTENTION_OTHER, TaskFilter.NONE, ctx),
                inbox,
                completed);
    }

    private Section section(long userId, TaskView view, TaskFilter filter, TaskContext ctx) {
        var page = tasks.find(userId, view, filter, null, 0, ITEMS_PER_SECTION, ctx);
        return new Section(page.totalItems(), page.items());
    }

    public record Summary(long total, long completed, long pending, long overdue, long inbox) {}

    public record Section(long total, List<TaskDto> items) {}

    public record Dashboard(
            Summary summary, Section today, Section tomorrow, Section upcoming, Section overdue,
            Section attention, Section inbox, Section completed) {}
}
