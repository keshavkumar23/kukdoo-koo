package com.kukdookoo.task;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Optional list filters, bound from query parameters. Empty or missing means "no restriction". */
public record TaskFilter(
        String q,
        List<Priority> priority,
        List<UUID> categoryId,
        List<TaskStatus> status,
        LocalDate from,
        LocalDate to) {

    public static final TaskFilter NONE = new TaskFilter(null, null, null, null, null, null);

    public static TaskFilter startingFrom(LocalDate from) {
        return new TaskFilter(null, null, null, null, from, null);
    }
}
