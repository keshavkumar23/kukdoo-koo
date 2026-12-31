package com.kukdookoo.user;

import java.util.List;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

/** Authenticated principal carrying the database user id, so services can scope every query by user. */
public class AppUserPrincipal extends org.springframework.security.core.userdetails.User {

    private final long userId;

    public AppUserPrincipal(User user) {
        super(user.getUsername(), user.getPasswordHash(), List.of(new SimpleGrantedAuthority("ROLE_USER")));
        this.userId = user.getId();
    }

    public long getUserId() {
        return userId;
    }
}
