package com.kukdookoo;

import jakarta.servlet.http.Cookie;
import java.util.stream.Stream;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * Sends the CSRF cookie and header the way the Angular app does. Spring Security's own test
 * {@code csrf()} replaces the cookie repository for the whole shared context, which would make the
 * cookie tests depend on the order test classes run in.
 */
public final class BrowserCsrf {

    private static final String TOKEN = "test-csrf-token";

    private BrowserCsrf() {}

    public static RequestPostProcessor csrf() {
        return request -> {
            var existing = request.getCookies() == null ? Stream.<Cookie>empty() : Stream.of(request.getCookies());
            request.setCookies(Stream.concat(existing, Stream.of(new Cookie("XSRF-TOKEN", TOKEN))).toArray(Cookie[]::new));
            request.addHeader("X-XSRF-TOKEN", TOKEN);
            return request;
        };
    }
}
