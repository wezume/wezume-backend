package com.example.vprofile.emailservices;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Date;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.vprofile.logincredentials.User;
import com.example.vprofile.logincredentials.UserService;
import com.example.vprofile.placementLogin.PlacementLogin;
import com.example.vprofile.placementLogin.PlacementRepository;
import com.example.vprofile.placementLogin.PlacementService;

/**
 * Email-link password reset for both account tables (user = job seekers / recruiters,
 * placement_login = placement/college accounts).
 */
@Service
public class PasswordResetService {

    private static final int MAX_PASSWORD_LENGTH = 100;
    private static final long EXPIRY_MS = 30L * 60 * 1000;      // link valid for 30 minutes
    private static final long COOLDOWN_MS = 60_000L;            // one email per address per minute

    private final SecureRandom random = new SecureRandom();
    private final Map<String, Long> lastRequestAt = new ConcurrentHashMap<>();

    @Autowired private PasswordResetTokenRepository tokenRepository;
    @Autowired private UserService userService;
    @Autowired private PlacementRepository placementRepository;
    @Autowired private PlacementService placementService;
    @Autowired private EmailService emailService;

    /**
     * Sends a reset link if the email belongs to an account. Always returns silently so the
     * caller can give the same response whether or not the account exists.
     */
    @Transactional
    public void requestReset(String email) {
        if (email == null || email.isBlank()) return;
        String key = email.trim().toLowerCase();

        long now = System.currentTimeMillis();
        Long last = lastRequestAt.get(key);
        if (last != null && now - last < COOLDOWN_MS) return;
        lastRequestAt.put(key, now);
        lastRequestAt.values().removeIf(t -> now - t > COOLDOWN_MS * 10);

        tokenRepository.deleteByExpiryDateBefore(new Date());

        Optional<User> user = userService.findByEmail(email.trim());
        if (user.isPresent()) {
            issue(PasswordResetToken.AccountType.USER, user.get().getId(),
                    user.get().getEmail(), user.get().getFirstName());
            return;
        }
        Optional<PlacementLogin> placement = placementRepository.findByEmail(email.trim());
        if (placement.isPresent()) {
            issue(PasswordResetToken.AccountType.PLACEMENT, placement.get().getId(),
                    placement.get().getEmail(), placement.get().getFirstname());
        }
    }

    private void issue(PasswordResetToken.AccountType type, Long accountId, String email, String name) {
        tokenRepository.deleteByAccountTypeAndAccountId(type, accountId); // only the newest link works
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        tokenRepository.save(new PasswordResetToken(hash(token), type, accountId,
                new Date(System.currentTimeMillis() + EXPIRY_MS)));
        emailService.sendPasswordResetEmail(email, token, name);
    }

    public static String validatePassword(String newPassword) {
        if (newPassword == null || newPassword.isBlank()) {
            return "Please enter a new password.";
        }
        if (newPassword.length() > MAX_PASSWORD_LENGTH) {
            return "Password is too long.";
        }
        return null;
    }

    /** @return true if the password was changed; false if the token is invalid or expired. */
    @Transactional
    public boolean resetPassword(String token, String newPassword) {
        if (token == null || token.isBlank()) return false;
        PasswordResetToken stored = tokenRepository.findByTokenHash(hash(token));
        if (stored == null) return false;

        if (stored.getExpiryDate().before(new Date())) {
            tokenRepository.delete(stored);
            return false;
        }

        boolean changed = false;
        // NOTE: login (LoginController) compares passwords as plain text for both tables,
        // so the new password is stored in the same form. Changing this must be done
        // together with login, as a separate migration.
        if (stored.getAccountType() == PasswordResetToken.AccountType.USER) {
            Optional<User> user = userService.findById(stored.getAccountId());
            if (user.isPresent()) {
                user.get().setPassword(newPassword);
                userService.saveUser(user.get());
                changed = true;
            }
        } else {
            Optional<PlacementLogin> placement = placementService.findById(stored.getAccountId());
            if (placement.isPresent()) {
                placement.get().setPassword(newPassword);
                placementService.savePlacementLogin(placement.get());
                changed = true;
            }
        }
        tokenRepository.delete(stored); // single use
        return changed;
    }

    private static String hash(String token) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
