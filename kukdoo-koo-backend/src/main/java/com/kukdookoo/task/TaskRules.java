package com.kukdookoo.task;

import com.kukdookoo.preferences.DateOnlyPolicy;
import java.time.LocalDate;

/**
 * Derived task conditions (docs/architecture.md §1). {@link TaskSpecifications} expresses the same
 * rules as SQL; TaskViewsTests checks that the two agree.
 */
public final class TaskRules {

    private TaskRules() {}

    public static boolean isOverdue(Task t, TaskContext ctx) {
        if (t.getStatus() != TaskStatus.PENDING) {
            return false;
        }
        if (t.getDueAt() != null) {
            return t.getDueAt().isBefore(ctx.now());
        }
        return isPastDateOnly(t, ctx) && ctx.dateOnlyPolicy() == DateOnlyPolicy.END_OF_DAY;
    }

    public static boolean isCarriedForward(Task t, TaskContext ctx) {
        return t.getStatus() == TaskStatus.PENDING
                && isPastDateOnly(t, ctx)
                && ctx.dateOnlyPolicy() == DateOnlyPolicy.CARRY_FORWARD;
    }

    public static boolean isRepeatedlyPostponed(Task t, TaskContext ctx) {
        return t.getStatus() == TaskStatus.PENDING && t.getPostponeCount() >= ctx.postponeThreshold();
    }

    /** A later day, or a later time on the same day. Adding or removing a time alone isn't postponing. */
    public static boolean isPostponement(LocalDate oldDate, String oldTime, LocalDate newDate, String newTime) {
        if (oldDate == null || newDate == null) {
            return false;
        }
        if (!oldDate.equals(newDate)) {
            return newDate.isAfter(oldDate);
        }
        return oldTime != null && newTime != null && newTime.compareTo(oldTime) > 0;
    }

    private static boolean isPastDateOnly(Task t, TaskContext ctx) {
        return t.getScheduledDate() != null
                && t.getScheduledTime() == null
                && t.getScheduledDate().isBefore(ctx.today());
    }
}
