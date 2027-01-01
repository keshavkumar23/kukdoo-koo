package com.kukdookoo.dashboard;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kukdookoo.ApiTestBase;
import org.junit.jupiter.api.Test;

class DashboardApiTests extends ApiTestBase {

    @Test
    void emptyDashboard() throws Exception {
        get("/dashboard").andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.total").value(0))
                .andExpect(jsonPath("$.today.items.length()").value(0));
    }

    @Test
    void attentionListsOnlyWhatOtherSectionsDoNot() throws Exception {
        task("important, no date", "\"priority\":\"CRITICAL\"");
        task("no date, low", "\"priority\":\"LOW\"");
        var overdue = task("postponed and overdue", at("2027-01-04", "09:00"));
        var future = task("postponed, future", at("2027-01-04", "17:00"));
        var allDay = task("postponed, today", on("2027-01-04"));
        var carried = task("postponed, carried forward", on("2027-01-03"));
        for (var id : java.util.List.of(overdue, future, allDay, carried)) {
            jdbc.update("update tasks set postpone_count = 3 where public_id = ?", id);
        }
        get("/dashboard")
                .andExpect(jsonPath("$.attention.items[*].title", org.hamcrest.Matchers.contains(
                        "postponed, future", "postponed, today", "important, no date")));
        get("/tasks?view=attention").andExpect(jsonPath("$.totalItems").value(5));
    }

    @Test
    void summaryAndSections() throws Exception {
        task("late", at("2027-01-04", "09:00"));
        task("tomorrow", on("2027-01-05"));
        task("later", on("2027-01-06"));
        post("/tasks/" + task("done", "") + "/complete", null);
        post("/tasks/" + task("dropped", "") + "/cancel", null);
        jdbc.update("update tasks set status = 'INBOX', priority = null where public_id = ?", task("captured", ""));
        delete("/tasks/" + task("deleted", ""));
        for (int i = 0; i < 6; i++) {
            task("today " + i, on("2027-01-04"));
        }

        get("/dashboard")
                .andExpect(jsonPath("$.summary.total").value(11))
                .andExpect(jsonPath("$.summary.completed").value(1))
                .andExpect(jsonPath("$.summary.pending").value(9))
                .andExpect(jsonPath("$.summary.overdue").value(1))
                .andExpect(jsonPath("$.summary.inbox").value(1))
                .andExpect(jsonPath("$.today.total").value(7))
                .andExpect(jsonPath("$.today.items.length()").value(5))
                .andExpect(jsonPath("$.tomorrow.items[0].title").value("tomorrow"))
                .andExpect(jsonPath("$.upcoming.total").value(1))
                .andExpect(jsonPath("$.upcoming.items[0].title").value("later"))
                .andExpect(jsonPath("$.attention.total").value(0)) // "late" is already under overdue
                .andExpect(jsonPath("$.inbox.items[0].title").value("captured"));
    }
}
