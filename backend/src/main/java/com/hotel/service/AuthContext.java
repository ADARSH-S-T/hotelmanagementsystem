package com.hotel.service;

import com.hotel.model.UserRole;

public class AuthContext {
    private final Long userId;
    private final UserRole role;

    public AuthContext(Long userId, UserRole role) {
        this.userId = userId;
        this.role = role;
    }

    public Long getUserId() {
        return userId;
    }

    public UserRole getRole() {
        return role;
    }

    public boolean isAdmin() {
        return role == UserRole.ADMIN;
    }
}
