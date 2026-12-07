package com.example.vprofile.emailservices;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/password")
public class PasswordResetController {

    public static final String SENT_MESSAGE =
            "If an account exists for this email, a password reset link has been sent.";

    @Autowired
    private PasswordResetService resetService;

    /** Always answers the same way, so it cannot be used to discover which emails are registered. */
    @PostMapping("/forgot")
    public ResponseEntity<Map<String, String>> forgot(@RequestBody Map<String, String> payload) {
        resetService.requestReset(payload.get("email"));
        return ResponseEntity.ok(Map.of("message", SENT_MESSAGE));
    }

    @PostMapping("/reset")
    public ResponseEntity<Map<String, String>> reset(@RequestBody Map<String, String> payload) {
        String problem = PasswordResetService.validatePassword(payload.get("newPassword"));
        if (problem != null) {
            return ResponseEntity.badRequest().body(Map.of("message", problem));
        }
        if (!resetService.resetPassword(payload.get("token"), payload.get("newPassword"))) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("message", "This reset link is invalid or has expired. Please request a new one."));
        }
        return ResponseEntity.ok(Map.of("message", "Password updated successfully."));
    }
}
