package com.kukdookoo.common.error;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.util.HtmlUtils;

/** Writes RFC 9457 problem+json bodies from servlet filters (outside the MVC exception handler). */
public final class ProblemResponses {

    private ProblemResponses() {}

    public static void write(HttpServletResponse res, HttpStatus status, String title, String detail)
            throws IOException {
        res.setStatus(status.value());
        res.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        res.setCharacterEncoding("UTF-8");
        res.getWriter().write("{\"type\":\"about:blank\",\"title\":\"%s\",\"status\":%d,\"detail\":\"%s\"}"
                .formatted(escape(title), status.value(), escape(detail)));
    }

    private static String escape(String s) {
        return HtmlUtils.htmlEscape(s).replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
