package com.example.vprofile.score;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import com.example.vprofile.logincredentials.User;
import com.example.vprofile.logincredentials.UserRepository;
import com.example.vprofile.placementLogin.PlacementLogin;
import com.example.vprofile.placementLogin.PlacementRepository;
import com.example.vprofile.videofolder.Video;
import com.example.vprofile.videofolder.VideoRepository;

class ScoreAccessTest {

    private final UserRepository users = mock(UserRepository.class);
    private final PlacementRepository placements = mock(PlacementRepository.class);
    private final VideoRepository videos = mock(VideoRepository.class);
    private final ScoreAccess access = new ScoreAccess();

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(access, "userRepository", users);
        ReflectionTestUtils.setField(access, "placementRepository", placements);
        ReflectionTestUtils.setField(access, "videoRepository", videos);
        Video video = new Video();
        video.setUserId(10L);                               // video 5 belongs to user 10
        when(videos.findById(5L)).thenReturn(Optional.of(video));
        when(users.findByEmail(any())).thenReturn(Optional.empty());
        when(placements.findByEmail(any())).thenReturn(Optional.empty());
    }

    @AfterEach
    void clear() { SecurityContextHolder.clearContext(); }

    private void loginAs(String email) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(email, null, null));
    }

    private void user(String email, long id, String role) {
        User u = new User();
        u.setId(id);
        u.setJobOption(role);
        when(users.findByEmail(email)).thenReturn(Optional.of(u));
    }

    @Test void notLoggedInIsDenied() { assertFalse(access.canView(5L)); }

    @Test void adminIsAllowed() { loginAs("pitch@wezume.com"); assertTrue(access.canView(5L)); }

    @Test void employerIsAllowed() { user("r@x.com", 1, "Employer"); loginAs("r@x.com"); assertTrue(access.canView(5L)); }

    @Test void investorIsAllowedCaseInsensitive() { user("i@x.com", 2, " investor "); loginAs("i@x.com"); assertTrue(access.canView(5L)); }

    @Test void ownerJobSeekerSeesOwnScore() { user("me@x.com", 10, "Job Seeker"); loginAs("me@x.com"); assertTrue(access.canView(5L)); }

    @Test void otherJobSeekerIsDenied() { user("o@x.com", 11, "Job Seeker"); loginAs("o@x.com"); assertFalse(access.canView(5L)); }

    @Test void userWithNoRoleIsDenied() { user("n@x.com", 12, null); loginAs("n@x.com"); assertFalse(access.canView(5L)); }

    @Test void placementAccountIsAllowed() {
        when(placements.findByEmail("p@x.com")).thenReturn(Optional.of(new PlacementLogin()));
        loginAs("p@x.com");
        assertTrue(access.canView(5L));
    }

    @Test void unknownAccountIsDenied() { loginAs("ghost@x.com"); assertFalse(access.canView(5L)); }
}
