package com.example.vprofile.logincredentials;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.vprofile.emailservices.VerificationTokenService;
import com.example.vprofile.cohort.CohortCodeRepository;
import com.example.vprofile.jwttoken.JwtUtil;
import com.example.vprofile.placementLogin.PlacementLogin;
import com.example.vprofile.placementLogin.PlacementRepository;
import com.example.vprofile.placementLogin.PlacementService;
import com.example.vprofile.videofolder.Video;
import com.example.vprofile.videofolder.VideoRepository;

@RestController
@RequestMapping("/api")
public class LoginController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private PlacementRepository placementRepository;

    @Autowired
    private PlacementService placementService;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private CohortCodeRepository cohortCodeRepository;

    @Autowired
    private VideoRepository videoRepository;

    @Autowired
    private VerificationTokenService verificationTokenService;

    // Roles whose accounts must verify their email before they can log in.
    private static final Set<String> VERIFICATION_REQUIRED_ROLES =
            Set.of("employer", "investor", "placementdrive", "academy");

    static boolean requiresVerification(String jobOption) {
        return jobOption != null && VERIFICATION_REQUIRED_ROLES.contains(jobOption.trim().toLowerCase());
    }

    private ResponseEntity<Map<String, Object>> emailNotVerifiedResponse(String email) {
        Map<String, Object> errorResponse = new HashMap<>();
        errorResponse.put("message", "Please verify your email before logging in.");
        errorResponse.put("code", "EMAIL_NOT_VERIFIED");
        errorResponse.put("email", email);
        return new ResponseEntity<>(errorResponse, HttpStatus.FORBIDDEN);
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody Map<String, String> payload) {
        String email = payload.get("email");
        String password = payload.get("password");

        // Try fetching user from the User table
        Optional<User> userOptional = userRepository.findByEmail(email);

        if (userOptional.isPresent()) {
            User user = userOptional.get();
            if (user.getPassword().equals(password)) {
                if (!user.isEnabled() && requiresVerification(user.getJobOption())) {
                    return emailNotVerifiedResponse(user.getEmail());
                }
                String token = jwtUtil.generateToken(user.getFirstName(), user.getEmail());
                Map<String, Object> response = new HashMap<>();
                response.put("token", token);
                response.put("jobOption", user.getJobOption());
                return ResponseEntity.ok(response);
            }
        }

        // Try fetching user from the PlacementLogin table
        Optional<PlacementLogin> placementLoginOptional = placementRepository.findByEmail(email);

        if (placementLoginOptional.isPresent()) {
            PlacementLogin placementLogin = placementLoginOptional.get();
            if (placementLogin.getPassword().equals(password)) {
                if (!placementLogin.isEnabled() && requiresVerification(placementLogin.getJobOption())) {
                    return emailNotVerifiedResponse(placementLogin.getEmail());
                }
                String token = jwtUtil.generateToken(placementLogin.getFirstname(), placementLogin.getEmail());
                Map<String, Object> response = new HashMap<>();
                response.put("token", token);
                response.put("jobOption", placementLogin.getJobOption());
                return ResponseEntity.ok(response);
            }
        }

        // If email and password don't match in either table
        Map<String, Object> errorResponse = new HashMap<>();
        errorResponse.put("message", "Invalid email or password!");
        return new ResponseEntity<>(errorResponse, HttpStatus.UNAUTHORIZED);
    }

    @PostMapping("/refresh-token")
    public ResponseEntity<Map<String, Object>> refreshToken(@RequestHeader("Authorization") String authHeader) {
        try {
            String token = authHeader.startsWith("Bearer ") ? authHeader.substring(7) : authHeader;
            String email = jwtUtil.extractEmailIgnoringExpiry(token);
            String name = jwtUtil.extractUsernameIgnoringExpiry(token);
            if (email == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("message", "Invalid token"));
            }
            String newToken = jwtUtil.generateToken(name != null ? name : email, email);
            return ResponseEntity.ok(Map.of("token", newToken));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Could not refresh token"));
        }
    }

    @GetMapping("/user-detail")
    public ResponseEntity<Map<String, Object>> getUserDetails(@RequestHeader("Authorization") String token) {
        // Extract email from the token
        String email = jwtUtil.extractEmail(token.replace("Bearer ", ""));

        // Try fetching user from the User table
        Optional<User> userOptional = userRepository.findByEmail(email);
        
        // Check if user exists in the User table
        if (userOptional.isPresent()) {
            User user = userOptional.get();
            // Fetch video details
            List<Map<String, Object>> videoDetails = getVideoDetailsByUserId(user.getId());
            // Prepare response with user data and video details
            return prepareResponse(user, videoDetails);
        }

        // If not found in User table, check PlacementLogin table
        Optional<PlacementLogin> placementLoginOptional = placementRepository.findByEmail(email);
        
        // Check if user exists in the PlacementLogin table
        if (placementLoginOptional.isPresent()) {
            PlacementLogin placementLogin = placementLoginOptional.get();
            // Fetch video details (if any) associated with the placement login
            List<Map<String, Object>> videoDetails = getVideoDetailsByUserId(placementLogin.getId());
            // Prepare response with placement login data and video details
            return prepareResponseFromPlacementLogin(placementLogin, videoDetails);
        }

        // If email and password don't match in either table
        Map<String, Object> errorResponse = new HashMap<>();
        errorResponse.put("message", "User not found!");
        return ResponseEntity.status(404).body(errorResponse);
    }

    // Helper method to prepare the response for the User table
    private ResponseEntity<Map<String, Object>> prepareResponse(User user, List<Map<String, Object>> videoDetails) {
        Map<String, Object> response = new HashMap<>();
        response.put("firstName", user.getFirstName());
        response.put("jobOption", user.getJobOption());
        response.put("userId", user.getId());
        response.put("email", user.getEmail());
        response.put("industry", user.getIndustry());
        response.put("currentEmployer", user.getCurrentEmployer());
        response.put("establishedYear", user.getEstablishedYear());
        response.put("keySkills", user.getKeySkills());
        response.put("currentRole", user.getCurrentRole());
        response.put("roleCode", user.getJobId());
        response.put("college", user.getCollege());
        response.put("phoneNumber", user.getPhoneNumber()); // Added phoneNumber
        response.put("videos", videoDetails);
        response.put("profileUrl",user.getProfilepicurl());
        response.put("experience", user.getExperience());
        response.put("education", user.getEducation());
        response.put("links", user.getLinks());
        response.put("verification_status", user.isEnabled() ? "verified" : "pending");
        response.put("verification_required", requiresVerification(user.getJobOption()));
        response.put("videoPrivate", user.isVideoPrivate());
        if (user.getCohortCodeId() != null) {
            cohortCodeRepository.findById(user.getCohortCodeId()).ifPresent(c -> response.put("cohortCode", c.getCode()));
        }

        return ResponseEntity.ok(response);
    }

    // Helper method to prepare the response for the PlacementLogin table
    private ResponseEntity<Map<String, Object>> prepareResponseFromPlacementLogin(PlacementLogin placementLogin, List<Map<String, Object>> videoDetails) {
        Map<String, Object> response = new HashMap<>();
        response.put("firstName", placementLogin.getFirstname());
        response.put("jobOption", placementLogin.getJobOption());
        response.put("userId", placementLogin.getId());
        response.put("email", placementLogin.getEmail());
        response.put("profilePic", placementLogin.getEmail()); // You can set default if not available
        response.put("college", placementLogin.getCollege());
        response.put("jobid", placementLogin.getJobid());
        response.put("phoneNumber", placementLogin.getPhoneNumber()); // Added phoneNumber
        response.put("videos", videoDetails);
        response.put("verification_status", placementLogin.isEnabled() ? "verified" : "pending");
        response.put("verification_required", requiresVerification(placementLogin.getJobOption()));

        return ResponseEntity.ok(response);
    }

    // Minimal abuse guard for the public resend endpoint: one email per address per minute.
    private static final long RESEND_COOLDOWN_MS = 60_000L;
    private final Map<String, Long> lastResendAt = new ConcurrentHashMap<>();

    @PostMapping("/verify/send")
    public ResponseEntity<Map<String, Object>> resendVerificationEmail(@RequestBody Map<String, String> payload) {
        String email = payload.get("email");
        if (email == null || email.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Email is required"));
        }

        long now = System.currentTimeMillis();
        String key = email.trim().toLowerCase();
        Long last = lastResendAt.get(key);
        if (last != null && now - last < RESEND_COOLDOWN_MS) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(Map.of("message", "Verification email was just sent. Please wait a minute before trying again."));
        }
        lastResendAt.put(key, now);
        lastResendAt.values().removeIf(t -> now - t > RESEND_COOLDOWN_MS * 10);

        Optional<User> userOptional = userService.findByEmail(email);
        if (userOptional.isPresent()) {
            User user = userOptional.get();
            if (user.isEnabled()) {
                return ResponseEntity.status(HttpStatus.CONFLICT)
                        .body(Map.of("message", "Email is already verified"));
            }
            verificationTokenService.createVerificationTokenForUser(user);
            return ResponseEntity.ok(Map.of("message", "Verification email sent"));
        }

        Optional<PlacementLogin> placementOptional = placementRepository.findByEmail(email);
        if (placementOptional.isPresent()) {
            PlacementLogin placement = placementOptional.get();
            if (placement.isEnabled()) {
                return ResponseEntity.status(HttpStatus.CONFLICT)
                        .body(Map.of("message", "Email is already verified"));
            }
            verificationTokenService.createVerificationTokenForPlacement(placement);
            return ResponseEntity.ok(Map.of("message", "Verification email sent"));
        }

        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("message", "No account found with this email"));
    }

    // Helper method to fetch video details by user ID
    private List<Map<String, Object>> getVideoDetailsByUserId(Long userId) {
        Optional<Video> userVideos = videoRepository.findByUserId(userId);
        return userVideos.stream().map(video -> {
            Map<String, Object> videoMap = new HashMap<>();
            videoMap.put("videoId", video.getId());
            videoMap.put("videoUrl", video.getUrl());
            videoMap.put("thumbnail", video.getThumbnailUrl());
            return videoMap;
        }).toList();
    }
}
