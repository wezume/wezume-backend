package com.example.vprofile.videofolder;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import com.example.vprofile.cohort.CohortCode;
import com.example.vprofile.cohort.CohortCodeService;
import com.example.vprofile.common.AdminAccess;
import com.example.vprofile.logincredentials.User;
import com.example.vprofile.logincredentials.UserRepository;
import com.example.vprofile.placementLogin.PlacementLogin;
import com.example.vprofile.placementLogin.PlacementRepository;

/**
 * Who may see private videos in lists (Discover, search, trending, job lists).
 *
 * Everyone: recruiters (Employer), investors and the admin.
 * A placement cell with a college code: private videos of its own students only.
 * Everyone else (jobseekers, freelancers, entrepreneurs, placement without a code): none,
 * including their own. The share link page does not use this, so it always plays.
 */
@Component
public class VideoVisibility {

    private static final Set<String> SEE_ALL_ROLES = Set.of("employer", "investor");
    // Keeps the list non-empty so it can be used directly in "NOT IN (...)".
    private static final Long NO_USER = -1L;

    @Autowired private UserRepository userRepository;
    @Autowired private PlacementRepository placementRepository;
    @Autowired private CohortCodeService cohortCodeService;

    /** Owners whose videos the current viewer must not see in lists. Never empty. */
    public List<Long> hiddenUserIds() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String email = auth == null ? null : auth.getName();
        if (email != null) {
            if (AdminAccess.isAdmin()) return List.of(NO_USER);

            Optional<User> user = userRepository.findByEmail(email);
            if (user.isPresent()) {
                String role = user.get().getJobOption();
                if (role != null && SEE_ALL_ROLES.contains(role.trim().toLowerCase())) return List.of(NO_USER);
                // Your own private video is hidden from your lists too (Discover etc.), so the switch
                // visibly works; Home / My Takes use their own endpoint and still show it.
                return withSentinel(new ArrayList<>(userRepository.findPrivateUserIds()));
            }

            Optional<PlacementLogin> placement = placementRepository.findByEmail(email);
            if (placement.isPresent() && placement.get().getCollegeCode() != null
                    && !placement.get().getCollegeCode().isBlank()) {
                List<Long> codeIds = cohortCodeService.codesOf(placement.get().getId()).stream()
                        .map(CohortCode::getId).toList();
                if (!codeIds.isEmpty()) return withSentinel(userRepository.findPrivateUserIdsOutside(codeIds));
            }
        }
        return withSentinel(userRepository.findPrivateUserIds());
    }

    private static List<Long> withSentinel(List<Long> ids) {
        List<Long> out = new ArrayList<>(ids);
        out.add(NO_USER);
        return out;
    }
}
