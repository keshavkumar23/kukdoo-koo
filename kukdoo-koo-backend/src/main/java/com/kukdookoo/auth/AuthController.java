package com.kukdookoo.auth;

import com.kukdookoo.user.AppUserPrincipal;
import com.kukdookoo.user.UserProfileService;
import com.kukdookoo.user.UserProfileService.UserProfile;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Login (POST /api/v1/auth/login) and logout (POST /api/v1/auth/logout) are handled by Spring Security
 * filters; see SecurityConfig. This controller only exposes the session helpers.
 */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final UserProfileService profiles;

    public AuthController(UserProfileService profiles) {
        this.profiles = profiles;
    }

    /** Issues the XSRF-TOKEN cookie so the SPA can make its first state-changing request (login). */
    @GetMapping("/csrf")
    ResponseEntity<Void> csrf(CsrfToken token) {
        token.getToken(); // forces the deferred token to be generated and written as a cookie
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    UserProfile me(@AuthenticationPrincipal AppUserPrincipal principal) {
        return profiles.getProfile(principal.getUserId());
    }
}
