package com.kukdookoo.task;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kukdookoo.ApiTestBase;
import com.kukdookoo.history.TaskEvent;
import com.kukdookoo.history.TaskHistory;
import com.kukdookoo.history.TaskHistoryRepository;
import com.kukdookoo.preferences.UserPreferences;
import com.kukdookoo.preferences.UserPreferencesRepository;
import com.kukdookoo.user.AppUserPrincipal;
import com.kukdookoo.user.User;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

class TaskApiTests extends ApiTestBase {

    @Autowired TaskHistoryRepository history;
    @Autowired UserPreferencesRepository preferences;

    private List<TaskHistory> timeline(String id) {
        return history.findTimeline(me.getUserId(), id);
    }

    private List<TaskEvent> events(String id) {
        return timeline(id).stream().map(TaskHistory::getEventType).toList();
    }

    @Test
    void createsWithAllFieldsAndReadsThemBack() throws Exception {
        String category = read(post("/categories", "{\"name\":\"Work\",\"color\":\"#2F6FED\"}"), "$.id");
        String id = read(post("/tasks", """
                {"title":"  Complete API documentation ","description":"All endpoints","notes":"Ask Ravi",
                 "priority":"HIGH","categoryId":"%s","scheduledDate":"2027-01-05","scheduledTime":"15:00"}"""
                .formatted(category)).andExpect(status().isCreated()), "$.id");

        get("/tasks/" + id).andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Complete API documentation"))
                .andExpect(jsonPath("$.description").value("All endpoints"))
                .andExpect(jsonPath("$.notes").value("Ask Ravi"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.priority").value("HIGH"))
                .andExpect(jsonPath("$.category.name").value("Work"))
                .andExpect(jsonPath("$.scheduledDate").value("2027-01-05"))
                .andExpect(jsonPath("$.scheduledTime").value("15:00"))
                .andExpect(jsonPath("$.timezone").value("Asia/Kolkata"))
                .andExpect(jsonPath("$.dueAt").value("2027-01-05T09:30:00Z"))
                .andExpect(jsonPath("$.createdAt").value(NOW))
                .andExpect(jsonPath("$.overdue").value(false));
        assertThat(events(id)).containsExactly(TaskEvent.CREATED);
        // The stored date must be the local date, whatever timezone the JVM runs in.
        assertThat(jdbc.queryForObject("select to_char(scheduled_date, 'YYYY-MM-DD HH24:MI') from tasks", String.class))
                .isEqualTo("2027-01-05 00:00");
    }

    @Test
    void titleAloneIsEnoughAndUsesTheDefaultPriority() throws Exception {
        post("/tasks", "{\"title\":\"Call mum\"}").andExpect(status().isCreated())
                .andExpect(jsonPath("$.priority").value("MEDIUM"))
                .andExpect(jsonPath("$.scheduledDate").doesNotExist());
    }

    @Test
    void invalidInputIsExplained() throws Exception {
        post("/tasks", "{\"title\":\"  \",\"scheduledDate\":\"2027-01-05\",\"scheduledTime\":\"25:00\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("title")))
                .andExpect(jsonPath("$.detail", containsString("scheduledTime")));
        post("/tasks", "{\"title\":\"x\",\"scheduledTime\":\"10:00\"}").andExpect(status().isBadRequest());
        post("/tasks", "{\"title\":\"x\",\"categoryId\":\"%s\"}".formatted(UUID.randomUUID()))
                .andExpect(status().isBadRequest());
        post("/tasks", "{\"title\":\"x\",\"priority\":\"URGENT\"}").andExpect(status().isBadRequest());
        get("/tasks?view=nonsense").andExpect(status().isBadRequest());
        get("/tasks?size=1000").andExpect(status().isBadRequest());
        get("/tasks?from=notadate").andExpect(status().isBadRequest());
        get("/tasks/not-a-uuid").andExpect(status().isBadRequest());
    }

    @Test
    void repeatingACreateWithTheSameIdDoesNotDuplicate() throws Exception {
        var id = UUID.randomUUID();
        var json = "{\"id\":\"%s\",\"title\":\"Once\"}".formatted(id);
        post("/tasks", json).andExpect(jsonPath("$.id").value(id.toString()));
        post("/tasks", json).andExpect(status().is2xxSuccessful()).andExpect(jsonPath("$.id").value(id.toString()));
        get("/tasks").andExpect(jsonPath("$.totalItems").value(1));

        delete("/tasks/" + id).andExpect(status().isNoContent());
        post("/tasks", json).andExpect(status().isConflict());
    }

    @Test
    void patchChangesOnlyWhatIsSentAndNullClears() throws Exception {
        var id = task("Old", "\"description\":\"keep\",\"notes\":\"drop\"," + at("2027-01-05", "15:00"));
        patch("/tasks/" + id, "{\"title\":\"New\",\"notes\":null}").andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("New"))
                .andExpect(jsonPath("$.description").value("keep"))
                .andExpect(jsonPath("$.notes").doesNotExist())
                .andExpect(jsonPath("$.scheduledTime").value("15:00"))
                .andExpect(jsonPath("$.rescheduleCount").value(0));
        assertThat(timeline(id)).last().satisfies(h -> {
            assertThat(h.getEventType()).isEqualTo(TaskEvent.UPDATED);
            assertThat(h.getChangesJson()).isEqualTo("{\"fields\":[\"title\",\"notes\"]}");
        });

        patch("/tasks/" + id, "{\"scheduledDate\":null}").andExpect(status().isOk())
                .andExpect(jsonPath("$.scheduledDate").doesNotExist())
                .andExpect(jsonPath("$.scheduledTime").doesNotExist())
                .andExpect(jsonPath("$.dueAt").doesNotExist());

        patch("/tasks/" + id, "{\"title\":\"\"}").andExpect(status().isBadRequest());
        patch("/tasks/" + id, "{\"priority\":null}").andExpect(status().isBadRequest());
        patch("/tasks/" + id, "{\"scheduledDate\":\"2027-01-06\",\"scheduledTime\":\"9am\"}").andExpect(status().isBadRequest());
    }

    @Test
    void patchThatChangesNothingWritesNoHistory() throws Exception {
        var id = task("Same", "");
        patch("/tasks/" + id, "{\"title\":\"Same\"}").andExpect(jsonPath("$.version").value(0));
        assertThat(events(id)).containsExactly(TaskEvent.CREATED);
    }

    @Test
    void staleVersionGets409WithTheCurrentCopy() throws Exception {
        var id = task("v0", "");
        patch("/tasks/" + id, "{\"title\":\"v1\"}").andExpect(jsonPath("$.version").value(1));

        send(body(MockMvcRequestBuilders.patch("/api/v1/tasks/" + id).header("If-Match", "0"), "{\"title\":\"mine\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.current.title").value("v1"))
                .andExpect(jsonPath("$.current.version").value(1));
        send(body(MockMvcRequestBuilders.patch("/api/v1/tasks/" + id).header("If-Match", "\"1\""), "{\"title\":\"mine\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void rescheduleCountsPostponementsAndKeepsTheOldSchedule() throws Exception {
        var id = task("Move me", at("2027-01-05", "11:00"));
        post("/tasks/" + id + "/reschedule", "{\"date\":\"2027-01-07\",\"time\":\"09:00\",\"reason\":\"Busy\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dueAt").value("2027-01-07T03:30:00Z"))
                .andExpect(jsonPath("$.rescheduleCount").value(1))
                .andExpect(jsonPath("$.postponeCount").value(1));
        post("/tasks/" + id + "/reschedule", "{\"date\":\"2027-01-06\"}")
                .andExpect(jsonPath("$.scheduledTime").doesNotExist())
                .andExpect(jsonPath("$.rescheduleCount").value(2))
                .andExpect(jsonPath("$.postponeCount").value(1));

        var entries = timeline(id);
        assertThat(events(id)).containsExactly(TaskEvent.CREATED, TaskEvent.POSTPONED, TaskEvent.RESCHEDULED);
        assertThat(entries.get(1).getOldScheduledDate()).isEqualTo(LocalDate.parse("2027-01-05"));
        assertThat(entries.get(1).getOldScheduledTime()).isEqualTo("11:00");
        assertThat(entries.get(1).getNewScheduledDate()).isEqualTo(LocalDate.parse("2027-01-07"));
        assertThat(entries.get(1).getReason()).isEqualTo("Busy");

        post("/tasks/" + id + "/reschedule", "{}").andExpect(status().isBadRequest());
    }

    @Test
    void schedulingForTheFirstTimeIsNotARescheduling() throws Exception {
        var id = task("Someday", "");
        post("/tasks/" + id + "/reschedule", "{\"date\":\"2027-01-06\"}")
                .andExpect(jsonPath("$.rescheduleCount").value(0));
    }

    @Test
    void threePostponementsNeedAttention() throws Exception {
        var id = task("Dentist", on("2027-01-05"));
        for (var day : List.of("06", "07", "08")) {
            post("/tasks/" + id + "/reschedule", "{\"date\":\"2027-01-" + day + "\"}");
        }
        get("/tasks/" + id).andExpect(jsonPath("$.repeatedlyPostponed").value(true));
        get("/tasks?view=attention").andExpect(jsonPath("$.totalItems").value(1));
    }

    @Test
    void completeThenReopen() throws Exception {
        var id = task("Finish", at("2027-01-03", "09:00"));
        get("/tasks/" + id).andExpect(jsonPath("$.overdue").value(true));
        post("/tasks/" + id + "/complete", null).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.completedAt").value(NOW))
                .andExpect(jsonPath("$.overdue").value(false));
        post("/tasks/" + id + "/complete", null).andExpect(status().isOk()); // double click
        patch("/tasks/" + id, "{\"title\":\"x\"}").andExpect(status().isConflict());
        post("/tasks/" + id + "/reschedule", "{\"date\":\"2027-01-06\"}").andExpect(status().isConflict());
        post("/tasks/" + id + "/cancel", null).andExpect(status().isConflict());

        post("/tasks/" + id + "/reopen", null).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.completedAt").doesNotExist());
        assertThat(events(id)).containsExactly(TaskEvent.CREATED, TaskEvent.COMPLETED, TaskEvent.REOPENED);
    }

    @Test
    void notRequiredAndCancelKeepTheOptionalReason() throws Exception {
        var a = task("A", "");
        post("/tasks/" + a + "/not-required", "{\"reason\":\"Client changed plans\"}")
                .andExpect(jsonPath("$.status").value("NOT_REQUIRED"))
                .andExpect(jsonPath("$.resolutionReason").value("Client changed plans"))
                .andExpect(jsonPath("$.resolvedAt").value(NOW))
                .andExpect(jsonPath("$.completedAt").doesNotExist());
        assertThat(timeline(a)).last().extracting(TaskHistory::getReason).isEqualTo("Client changed plans");
        var b = task("B", "");
        post("/tasks/" + b + "/cancel", null).andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void discardingAnInboxItemWithoutPriorityWorks() throws Exception {
        var id = task("Captured", "");
        jdbc.update("update tasks set status = 'INBOX', priority = null where public_id = ?", id);
        post("/tasks/" + id + "/complete", null).andExpect(status().isConflict());
        post("/tasks/" + id + "/cancel", null).andExpect(status().isOk())
                .andExpect(jsonPath("$.priority").value("MEDIUM"));
    }

    @Test
    void duplicateStartsFresh() throws Exception {
        var id = task("Report", "\"priority\":\"HIGH\",\"notes\":\"n\"," + on("2027-01-05"));
        post("/tasks/" + id + "/reschedule", "{\"date\":\"2027-01-06\"}");
        post("/tasks/" + id + "/complete", null);
        post("/tasks/" + id + "/duplicate", null).andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Report (copy)"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.priority").value("HIGH"))
                .andExpect(jsonPath("$.notes").value("n"))
                .andExpect(jsonPath("$.scheduledDate").value("2027-01-06"))
                .andExpect(jsonPath("$.rescheduleCount").value(0));
        var longest = task("x".repeat(500), "");
        post("/tasks/" + longest + "/duplicate", null).andExpect(status().isCreated());
    }

    @Test
    void deletedTasksDisappearButLeaveATombstone() throws Exception {
        var id = task("Gone", "");
        delete("/tasks/" + id).andExpect(status().isNoContent());
        get("/tasks/" + id).andExpect(status().isNotFound());
        get("/tasks").andExpect(jsonPath("$.totalItems").value(0));
        delete("/tasks/" + id).andExpect(status().isNotFound());
        assertThat(jdbc.queryForObject("select count(*) from tasks where deleted_at is not null", Integer.class)).isEqualTo(1);
    }

    @Test
    void anotherUsersTasksAreInvisible() throws Exception {
        var id = task("Private", "");
        String category = read(post("/categories", "{\"name\":\"Mine\"}"), "$.id");

        var other = users.saveAndFlush(new User("other", "{noop}x", "Other"));
        preferences.saveAndFlush(new UserPreferences(other, "Europe/London"));
        me = new AppUserPrincipal(other);
        get("/tasks").andExpect(jsonPath("$.totalItems").value(0));
        get("/tasks/" + id).andExpect(status().isNotFound());
        patch("/tasks/" + id, "{\"title\":\"x\"}").andExpect(status().isNotFound());
        post("/tasks/" + id + "/complete", null).andExpect(status().isNotFound());
        delete("/tasks/" + id).andExpect(status().isNotFound());
        post("/tasks", "{\"id\":\"%s\",\"title\":\"x\"}".formatted(id)).andExpect(status().isConflict());
        post("/tasks", "{\"title\":\"x\",\"categoryId\":\"%s\"}".formatted(category)).andExpect(status().isBadRequest());
        delete("/categories/" + category).andExpect(status().isNotFound());
    }

    @Test
    void requiresSignIn() throws Exception {
        mvc.perform(MockMvcRequestBuilders.get("/api/v1/tasks")).andExpect(status().isUnauthorized());
        mvc.perform(MockMvcRequestBuilders.get("/api/v1/dashboard")).andExpect(status().isUnauthorized());
    }
}
