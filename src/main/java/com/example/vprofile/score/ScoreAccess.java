package com.example.vprofile.score;

import java.util.Optional;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import com.example.vprofile.common.AdminAccess;
import com.example.vprofile.logincredentials.User;
import com.example.vprofile.logincredentials.UserRepository;
import com.example.vprofile.placementLogin.PlacementRepository;
import com.example.vprofile.videofolder.Video;
import com.example.vprofile.videofolder.VideoRepository;

/**
 * AI scores are for recruiters. Job seekers only get feedback on their OWN video.
 *
 * Allowed: recruiter-type accounts (Employer, Investor, PlacementDrive, Academy and every
 * placement_login account), the admin, and the owner of the video.
 */
@Component
public class ScoreAccess {

    private static final Set<String> RECRUITER_ROLES = Set.of("employer", "investor", "placementdrive", "academy");

    @Autowired private UserRepository userRepository;
    @Autowired private PlacementRepository placementRepository;
    @Autowired private VideoRepository videoRepository;

    public boolean canView(Long videoId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null) return false;
        if (AdminAccess.isAdmin()) return true;

        String email = auth.getName();
        Optional<User> user = userRepository.findByEmail(email);
        if (user.isPresent()) {
            String role = user.get().getJobOption();
            if (role != null && RECRUITER_ROLES.contains(role.trim().toLowerCase())) return true;
            Optional<Video> video = videoRepository.findById(videoId);
            return video.isPresent() && user.get().getId().equals(video.get().getUserId());
        }
        return placementRepository.findByEmail(email).isPresent();
    }

    public static ResponseEntity<String> denied() {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("AI scores are available to recruiters only.");
    }
}
