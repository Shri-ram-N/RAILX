package com.railx.service.auth;

import java.util.Objects;

import org.slf4j.MDC;

import com.railx.model.User;
import com.railx.model.enums.UserRole;

public class SessionManager {
    private User user;

    public void startSession(User user) {
        Objects.requireNonNull(user, "User cannot be null");
        this.user = user;
        MDC.put("userId", String.valueOf(user.getId()));
    }

    public void endSession() {
        this.user = null;
        MDC.remove("userId");
    }

    public boolean isLoggedIn(){
        return this.user != null;
    }

    public User getCurrentUser(){
       return this.user;
    } 

    public Long getCurrentUserId(){
        return this.user != null ? this.user.getId() : null;
    }

    public boolean isAdmin(){
        return user != null && user.getRole() == UserRole.ADMIN;
    }

    public boolean isPassenger(){
        return user != null && user.getRole() == UserRole.PASSENGER;
    }

    public void requireAdmin() {
        if (!isAdmin()) throw new SecurityException("Admin access required.");
    }
}
