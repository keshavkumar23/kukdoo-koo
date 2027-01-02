package com.kukdookoo.task;

import com.kukdookoo.task.TaskDtos.TaskPage;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Read side: task lists and counts. */
@Service
@Transactional(readOnly = true)
public class TaskQueryService {

    private final TaskRepository tasks;
    private final TaskContextProvider contexts;

    public TaskQueryService(TaskRepository tasks, TaskContextProvider contexts) {
        this.tasks = tasks;
        this.contexts = contexts;
    }

    public TaskPage find(long userId, TaskView view, TaskFilter filter, TaskSort sort, int page, int size) {
        return find(userId, view, filter, sort, page, size, contexts.forUser(userId));
    }

    public TaskPage find(long userId, TaskView view, TaskFilter filter, TaskSort sort, int page, int size,
            TaskContext ctx) {
        var effectiveSort = sort != null ? sort
                : view == TaskView.COMPLETED ? TaskSort.RECENTLY_COMPLETED : TaskSort.SCHEDULE;
        var spec = Specification.allOf(
                TaskSpecifications.ownedBy(userId),
                TaskSpecifications.inView(view, ctx),
                TaskSpecifications.matching(filter),
                TaskSpecifications.sortedBy(effectiveSort));
        return TaskPage.of(tasks.findAll(spec, PageRequest.of(page, size)), ctx);
    }

    /** Everything except Inbox items, which are counted separately. */
    public long countOrganised(long userId) {
        return tasks.count(TaskSpecifications.ownedBy(userId).and(TaskSpecifications.notInbox()));
    }

    public long countByStatus(long userId, TaskStatus status) {
        return tasks.count(TaskSpecifications.ownedBy(userId).and(TaskSpecifications.hasStatus(status)));
    }
}
