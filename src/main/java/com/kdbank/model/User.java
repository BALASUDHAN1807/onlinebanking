package com.kdbank.model;

import java.time.LocalDateTime;

public record User(int id, String username, String fullName, String phone, String email,
                   String passwordHash, String role, LocalDateTime lockedUntil,
                   int sessionVersion, LocalDateTime createdAt) {

    public boolean admin() {
        return "ADMIN".equals(role);
    }

    public boolean lockedAt(LocalDateTime now) {
        return lockedUntil != null && lockedUntil.isAfter(now);
    }

    /** Keeps the password hash out of logs. */
    @Override
    public String toString() {
        return "User[" + id + ", " + username + "]";
    }
}
