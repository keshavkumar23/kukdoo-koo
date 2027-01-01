package com.kukdookoo;

import static com.kukdookoo.BrowserCsrf.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import com.jayway.jsonpath.JsonPath;
import com.kukdookoo.user.AppUserPrincipal;
import com.kukdookoo.user.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/** Signed-in API calls against real Oracle. Each test starts at 2027-01-04 (Monday) 10:00 in Kolkata, no tasks. */
@IntegrationTest
public abstract class ApiTestBase {

    protected static final String NOW = "2027-01-04T04:30:00Z";

    @Autowired protected MockMvc mvc;
    @Autowired protected MutableClock clock;
    @Autowired protected JdbcTemplate jdbc;
    @Autowired protected UserRepository users;
    protected AppUserPrincipal me;

    @BeforeEach
    void cleanSlate() {
        cleanUp();
        clock.set(NOW);
        me = new AppUserPrincipal(users.findByUsername(IntegrationTest.USERNAME).orElseThrow());
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("delete from tasks");
        jdbc.update("delete from task_categories");
        jdbc.update("delete from users where username <> ?", IntegrationTest.USERNAME);
        jdbc.update("update user_preferences set timezone = 'Asia/Kolkata', date_only_policy = 'CARRY_FORWARD'");
        clock.reset();
    }

    protected ResultActions get(String path) throws Exception {
        return send(MockMvcRequestBuilders.get("/api/v1" + path));
    }

    protected ResultActions post(String path, String json) throws Exception {
        return send(body(MockMvcRequestBuilders.post("/api/v1" + path), json));
    }

    protected ResultActions patch(String path, String json) throws Exception {
        return send(body(MockMvcRequestBuilders.patch("/api/v1" + path), json));
    }

    protected ResultActions delete(String path) throws Exception {
        return send(MockMvcRequestBuilders.delete("/api/v1" + path));
    }

    protected ResultActions send(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.with(user(me)).with(csrf()));
    }

    protected static MockHttpServletRequestBuilder body(MockHttpServletRequestBuilder request, String json) {
        return json == null ? request : request.contentType(MediaType.APPLICATION_JSON).content(json);
    }

    protected static <T> T read(ResultActions result, String path) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), path);
    }

    /** Creates a task and returns its id. Extra is more JSON members, e.g. {@code "priority":"HIGH"}. */
    protected String task(String title, String extra) throws Exception {
        return read(post("/tasks", "{\"title\":\"%s\"%s}".formatted(title, extra.isEmpty() ? "" : "," + extra)), "$.id");
    }

    protected static String on(String date) {
        return "\"scheduledDate\":\"" + date + "\"";
    }

    protected static String at(String date, String time) {
        return on(date) + ",\"scheduledTime\":\"" + time + "\"";
    }
}
