package com.example.vprofile.common;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class AdminAccess {

    public static final String ADMIN_EMAIL = "pitch@wezume.com";

    private AdminAccess() {
    }

    public static boolean isAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getName() != null && ADMIN_EMAIL.equalsIgnoreCase(auth.getName());
    }

    public static ResponseEntity<?> forbidden() {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("message", "You don't have edit access to this list."));
    }
}
