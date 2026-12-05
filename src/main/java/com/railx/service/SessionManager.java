package com.railx.service;

import java.util.Objects;

import com.railx.model.User;
import com.railx.model.enums.UserRole;

public class SessionManager {
    private User user;

    public void startSession(User user){
        Objects.requireNonNull(user,"User cannot be null");
        this.user = user;
    }

    public void endSession(){
        this.user = null;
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
}
