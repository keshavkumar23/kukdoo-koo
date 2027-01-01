package com.kukdookoo.task;

import com.kukdookoo.common.error.ConflictException;
import com.kukdookoo.task.TaskDtos.TaskDto;

/** The client edited an old version. Carries the server's current copy so the client can resolve it. */
public class TaskVersionConflictException extends ConflictException {

    private final transient TaskDto current;

    public TaskVersionConflictException(TaskDto current) {
        super("This task was changed elsewhere. Reload it and try again.");
        this.current = current;
    }

    public TaskDto getCurrent() {
        return current;
    }
}
