package com.kukdookoo.task;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.kukdookoo.ApiTestBase;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Which tasks each view, filter and sort returns. Now = Mon 2027-01-04 10:00 in Kolkata. */
class TaskViewsTests extends ApiTestBase {

    private List<String> titles(String query) throws Exception {
        return read(get("/tasks?size=100&" + query), "$.items[*].title");
    }

    private void sampleTasks() throws Exception {
        task("yesterday 9am", at("2027-01-03", "09:00"));
        task("yesterday all day", on("2027-01-03"));
        task("today 9am", at("2027-01-04", "09:00"));
        task("today 5pm", at("2027-01-04", "17:00"));
        task("today all day", on("2027-01-04"));
        task("tomorrow", on("2027-01-05"));
        task("next week", on("2027-01-11"));
        task("someday high", "\"priority\":\"HIGH\"");
        task("someday low", "\"priority\":\"LOW\"");
        post("/tasks/" + task("done", on("2027-01-04")) + "/complete", null);
    }

    @Test
    void viewsWithCarryForward() throws Exception {
        sampleTasks();
        assertThat(titles("view=today")).containsExactly("yesterday all day", "today 9am", "today 5pm", "today all day");
        assertThat(titles("view=tomorrow")).containsExactly("tomorrow");
        assertThat(titles("view=upcoming")).containsExactly("tomorrow", "next week");
        assertThat(titles("view=overdue")).containsExactly("yesterday 9am", "today 9am");
        assertThat(titles("view=completed")).containsExactly("done");
        assertThat(titles("view=attention")).containsExactly("yesterday 9am", "yesterday all day", "today 9am", "someday high");
        assertThat(titles("view=inbox")).isEmpty();
        assertThat(titles("view=all")).hasSize(10);
    }

    @Test
    void viewsWithEndOfDayPolicy() throws Exception {
        sampleTasks();
        jdbc.update("update user_preferences set date_only_policy = 'END_OF_DAY'");
        assertThat(titles("view=overdue")).containsExactly("yesterday 9am", "yesterday all day", "today 9am");
        assertThat(titles("view=today")).containsExactly("today 9am", "today 5pm", "today all day");
    }

    /** The SQL in TaskSpecifications and the Java in TaskRules must agree, in each timezone and policy. */
    @Test
    void queriesAgreeWithTheDerivedFlags() throws Exception {
        for (var zone : List.of("Asia/Kolkata", "America/New_York", "Europe/London")) {
            for (var policy : List.of("CARRY_FORWARD", "END_OF_DAY")) {
                jdbc.update("delete from tasks");
                jdbc.update("update user_preferences set timezone = ?, date_only_policy = ?", zone, policy);
                clock.set("2027-01-04T02:00:00Z"); // Monday in Kolkata and London, still Sunday in New York
                sampleTasks();
                List<String> flagged = read(get("/tasks?size=100"), "$.items[?(@.overdue == true)].title");
                assertThat(titles("view=overdue")).as(zone + " " + policy).containsExactlyInAnyOrderElementsOf(flagged);
                List<String> carried = read(get("/tasks?size=100"), "$.items[?(@.carriedForward == true)].title");
                assertThat(titles("view=today")).as(zone + " " + policy).containsAll(carried);
            }
        }
    }

    @Test
    void todayChangesAtLocalMidnight() throws Exception {
        task("monday", on("2027-01-04"));
        clock.set("2027-01-03T18:29:59Z"); // 23:59:59 Sunday in Kolkata
        assertThat(titles("view=today")).isEmpty();
        assertThat(titles("view=tomorrow")).containsExactly("monday");
        clock.set("2027-01-03T18:30:00Z");
        assertThat(titles("view=today")).containsExactly("monday");
    }

    @Test
    void filtersCombine() throws Exception {
        String work = read(post("/categories", "{\"name\":\"Work\"}"), "$.id");
        String home = read(post("/categories", "{\"name\":\"Home\"}"), "$.id");
        task("a", "\"priority\":\"HIGH\",\"categoryId\":\"" + work + "\"," + on("2027-01-05"));
        task("b", "\"priority\":\"LOW\",\"categoryId\":\"" + work + "\"," + on("2027-01-10"));
        task("c", "\"priority\":\"CRITICAL\",\"categoryId\":\"" + home + "\"");
        var d = task("d", "\"priority\":\"HIGH\"");
        post("/tasks/" + d + "/cancel", null);

        assertThat(titles("priority=HIGH,CRITICAL")).containsExactlyInAnyOrder("a", "c", "d");
        assertThat(titles("priority=HIGH&status=PENDING")).containsExactly("a");
        assertThat(titles("categoryId=" + work + "," + home)).containsExactlyInAnyOrder("a", "b", "c");
        assertThat(titles("categoryId=" + work + "&from=2027-01-06")).containsExactly("b");
        assertThat(titles("from=2027-01-05&to=2027-01-05")).containsExactly("a");
        assertThat(titles("status=PENDING&status=CANCELLED")).hasSize(4);
    }

    @Test
    void searchCoversTextFieldsIgnoresCaseAndTreatsWildcardsLiterally() throws Exception {
        task("Pay electricity bill", "");
        task("Budget", "\"description\":\"Compare ELECTRICITY plans\"");
        task("Shopping", "\"notes\":\"electricity tester\"");
        task("Save 50% today", "");
        task("Save 500 today", "");
        assertThat(titles("q=Electricity")).hasSize(3);
        assertThat(titles("q=50%")).containsExactly("Save 50% today");
        assertThat(titles("q=a_d")).isEmpty();
        assertThat(titles("q=nothing")).isEmpty();
    }

    @Test
    void sortsAndPages() throws Exception {
        task("b low", "\"priority\":\"LOW\"," + on("2027-01-05"));
        task("a critical", "\"priority\":\"CRITICAL\"");
        task("C medium", on("2027-01-06"));
        assertThat(titles("")).containsExactly("b low", "C medium", "a critical");
        assertThat(titles("sort=PRIORITY")).containsExactly("a critical", "C medium", "b low");
        assertThat(titles("sort=TITLE")).containsExactly("a critical", "b low", "C medium");
        get("/tasks?size=2&page=1")
                .andExpect(jsonPath("$.totalItems").value(3))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.items.length()").value(1));
    }
}
