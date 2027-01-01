package com.kukdookoo.task;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kukdookoo.preferences.DateOnlyPolicy;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TaskRulesTests {

    private static Task task(String zone, String date, String time) {
        var t = new Task(UUID.randomUUID(), 1, TaskStatus.PENDING, "t", Priority.MEDIUM, TaskSource.MANUAL, ZoneId.of(zone));
        t.schedule(date == null ? null : LocalDate.parse(date), time, ZoneId.of(zone));
        return t;
    }

    private static TaskContext ctx(String zone, String now, DateOnlyPolicy policy) {
        return new TaskContext(Instant.parse(now), ZoneId.of(zone), policy, 3, Priority.MEDIUM);
    }

    @ParameterizedTest
    @CsvSource({
        // Kolkata is UTC+5:30 all year.
        "Asia/Kolkata,     2027-01-01, 15:00, 2027-01-01T09:30:00Z",
        "Asia/Kolkata,     2027-01-01, 00:15, 2026-12-31T18:45:00Z",
        // New York and London change offset with daylight saving.
        "America/New_York, 2027-01-15, 09:00, 2027-01-15T14:00:00Z",
        "America/New_York, 2027-07-15, 09:00, 2027-07-15T13:00:00Z",
        "Europe/London,    2027-07-15, 09:00, 2027-07-15T08:00:00Z",
        // 02:30 doesn't exist on the spring-forward day; it moves to 03:30 EDT.
        "America/New_York, 2027-03-14, 02:30, 2027-03-14T07:30:00Z",
    })
    void dueInstantFollowsTheTimezone(String zone, String date, String time, String expected) {
        assertThat(task(zone, date, time).getDueAt()).isEqualTo(expected);
    }

    @Test
    void timedTaskIsOverdueOnlyAfterItsInstant() {
        var t = task("Asia/Kolkata", "2027-01-01", "15:00");
        assertThat(TaskRules.isOverdue(t, ctx("Asia/Kolkata", "2027-01-01T09:30:00Z", DateOnlyPolicy.CARRY_FORWARD))).isFalse();
        assertThat(TaskRules.isOverdue(t, ctx("Asia/Kolkata", "2027-01-01T09:30:01Z", DateOnlyPolicy.CARRY_FORWARD))).isTrue();
    }

    @ParameterizedTest
    @CsvSource({
        // One second either side of local midnight.
        "Asia/Kolkata,     2027-01-01T18:29:59Z, false",
        "Asia/Kolkata,     2027-01-01T18:30:00Z, true",
        "America/New_York, 2027-01-02T04:59:59Z, false",
        "America/New_York, 2027-01-02T05:00:00Z, true",
    })
    void dateOnlyTaskPassesAtLocalMidnight(String zone, String now, boolean passed) {
        var t = task(zone, "2027-01-01", null);
        var carry = ctx(zone, now, DateOnlyPolicy.CARRY_FORWARD);
        assertThat(TaskRules.isCarriedForward(t, carry)).isEqualTo(passed);
        assertThat(TaskRules.isOverdue(t, carry)).isFalse();

        var endOfDay = ctx(zone, now, DateOnlyPolicy.END_OF_DAY);
        assertThat(TaskRules.isOverdue(t, endOfDay)).isEqualTo(passed);
        assertThat(TaskRules.isCarriedForward(t, endOfDay)).isFalse();
    }

    @Test
    void closedTasksAreNeverOverdue() {
        var t = task("Asia/Kolkata", "2027-01-01", "15:00");
        t.resolve(TaskStatus.COMPLETED, Instant.parse("2027-01-05T00:00:00Z"), null);
        assertThat(TaskRules.isOverdue(t, ctx("Asia/Kolkata", "2027-02-01T00:00:00Z", DateOnlyPolicy.END_OF_DAY))).isFalse();
    }

    @ParameterizedTest
    @CsvSource({
        "2027-01-01, 10:00, 2027-01-02, 09:00, true",
        "2027-01-01, 10:00, 2027-01-01, 11:00, true",
        "2027-01-01, 10:00, 2027-01-01, 09:00, false",
        "2027-01-02,      , 2027-01-01,      , false",
        "2027-01-01,      , 2027-01-02,      , true",
        "2027-01-01,      , 2027-01-01, 15:00, false",
        "2027-01-01, 15:00, 2027-01-01,      , false",
        ",                , 2027-01-01, 15:00, false",
    })
    void postponingMeansLater(LocalDate oldDate, String oldTime, LocalDate newDate, String newTime, boolean expected) {
        assertThat(TaskRules.isPostponement(oldDate, oldTime, newDate, newTime)).isEqualTo(expected);
    }

    @Test
    void timeWithoutDateIsRejected() {
        assertThatThrownBy(() -> task("Asia/Kolkata", null, "10:00")).isInstanceOf(IllegalArgumentException.class);
    }
}
