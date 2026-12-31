package com.kukdookoo.auth;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kukdookoo.IntegrationTest;
import com.kukdookoo.config.SecurityConfig;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
class AuthFlowTests {

    @Autowired MockMvc mvc;

    @Test
    void healthIsPublic() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    @Test
    void otherActuatorEndpointsAreNotExposed() throws Exception {
        mvc.perform(get("/actuator/env")).andExpect(status().is4xxClientError());
    }

    @Test
    void apiRequiresAuthenticationAndReturns401NotRedirect() throws Exception {
        mvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void csrfEndpointIssuesXsrfCookie() throws Exception {
        mvc.perform(get("/api/v1/auth/csrf"))
                .andExpect(status().isNoContent())
                .andExpect(cookie().exists("XSRF-TOKEN"));
    }

    @Test
    void loginWithoutCsrfTokenIsRejected() throws Exception {
        mvc.perform(login(IntegrationTest.PASSWORD)).andExpect(status().isForbidden());
    }

    @Test
    void wrongPasswordReturnsProblemDetail() throws Exception {
        mvc.perform(login("wrong").with(csrf()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("Login failed"));
    }

    @Test
    void loginThenMeReturnsProfile() throws Exception {
        var session = (MockHttpSession) mvc.perform(login(IntegrationTest.PASSWORD).with(csrf()))
                .andExpect(status().isNoContent())
                .andReturn().getRequest().getSession();

        mvc.perform(get("/api/v1/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(IntegrationTest.USERNAME))
                .andExpect(jsonPath("$.displayName").value("Test User"))
                .andExpect(jsonPath("$.timezone").value("Asia/Kolkata"));
    }

    @Test
    void rememberMeCookieAuthenticatesWithoutSession() throws Exception {
        Cookie rememberMe = mvc.perform(login(IntegrationTest.PASSWORD).param("rememberMe", "true").with(csrf()))
                .andExpect(status().isNoContent())
                .andExpect(cookie().exists(SecurityConfig.REMEMBER_ME_COOKIE))
                .andReturn().getResponse().getCookie(SecurityConfig.REMEMBER_ME_COOKIE);

        mvc.perform(get("/api/v1/auth/me").cookie(rememberMe))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(IntegrationTest.USERNAME));
    }

    @Test
    void logoutEndsSession() throws Exception {
        var session = (MockHttpSession) mvc.perform(login(IntegrationTest.PASSWORD).with(csrf()))
                .andReturn().getRequest().getSession();

        mvc.perform(post("/api/v1/auth/logout").session(session).with(csrf())).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/auth/me").session(session)).andExpect(status().isUnauthorized());
    }

    private static org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder login(String password) {
        return post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("username", IntegrationTest.USERNAME)
                .param("password", password);
    }
}
