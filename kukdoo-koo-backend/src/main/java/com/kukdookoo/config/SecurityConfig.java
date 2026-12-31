package com.kukdookoo.config;

import com.kukdookoo.common.error.ProblemResponses;
import java.time.Duration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.authentication.rememberme.TokenBasedRememberMeServices;
import org.springframework.util.StringUtils;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Single-user security: session-cookie form login (JSON responses, no redirects), remember-me,
 * cookie-based CSRF for the Angular SPA, and everything under /api requires authentication.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    public static final String SESSION_COOKIE = "KUKDOO_SESSION";
    public static final String REMEMBER_ME_COOKIE = "KUKDOO_REMEMBER_ME";
    public static final String REMEMBER_ME_PARAM = "rememberMe";

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http, KukdooProperties props, UserDetailsService userDetailsService) throws Exception {
        String key = props.security().rememberMeKey();
        if (!StringUtils.hasText(key) || key.length() < 32) {
            throw new IllegalStateException(
                    "KUKDOO_REMEMBER_ME_KEY must be set to a random string of at least 32 characters (see .env.example)");
        }
        var rememberMe = new TokenBasedRememberMeServices(key, userDetailsService);
        rememberMe.setParameter(REMEMBER_ME_PARAM);
        rememberMe.setCookieName(REMEMBER_ME_COOKIE);
        rememberMe.setTokenValiditySeconds((int) Duration.ofDays(props.security().rememberMeDays()).toSeconds());
        rememberMe.setUseSecureCookie(false); // local http; set true when served over HTTPS

        http.authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/v1/auth/login", "/api/v1/auth/csrf").permitAll()
                        .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                        .requestMatchers("/api/**", "/actuator/**").authenticated()
                        .anyRequest().permitAll())
                .csrf(csrf -> csrf.spa())
                .cors(Customizer.withDefaults())
                .formLogin(form -> form
                        .loginProcessingUrl("/api/v1/auth/login")
                        .successHandler((req, res, auth) -> res.setStatus(HttpStatus.NO_CONTENT.value()))
                        .failureHandler((req, res, ex) -> ProblemResponses.write(
                                res, HttpStatus.UNAUTHORIZED, "Login failed", "Incorrect username or password.")))
                .rememberMe(rm -> rm.rememberMeServices(rememberMe).key(key))
                .logout(logout -> logout
                        .logoutUrl("/api/v1/auth/logout")
                        .deleteCookies(SESSION_COOKIE, REMEMBER_ME_COOKIE)
                        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))
                .exceptionHandling(ex -> ex.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)));
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    /** CORS is off unless origins are configured; in dev the Angular proxy makes everything same-origin. */
    @Bean
    CorsConfigurationSource corsConfigurationSource(KukdooProperties props) {
        var source = new UrlBasedCorsConfigurationSource();
        var origins = props.security().corsAllowedOrigins();
        if (!origins.isEmpty()) {
            var cors = new CorsConfiguration();
            cors.setAllowedOrigins(origins);
            cors.addAllowedMethod("*");
            cors.addAllowedHeader("*");
            cors.setAllowCredentials(true);
            source.registerCorsConfiguration("/api/**", cors);
        }
        return source;
    }
}
