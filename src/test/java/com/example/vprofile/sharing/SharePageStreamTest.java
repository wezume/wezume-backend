package com.example.vprofile.sharing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;

import com.example.vprofile.logincredentials.User;
import com.example.vprofile.logincredentials.UserRepository;
import com.example.vprofile.videofolder.Video;
import com.example.vprofile.videofolder.VideoRepository;

class SharePageStreamTest {

    private static final String TOKEN = "AbCdEfGh1234";
    private final UserRepository users = mock(UserRepository.class);
    private final VideoRepository videos = mock(VideoRepository.class);
    private final SharePageController c = new SharePageController();
    private long exp;
    private String sig;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(c, "userRepository", users);
        ReflectionTestUtils.setField(c, "videoRepository", videos);
        ReflectionTestUtils.setField(c, "mediaSecret", "test-secret");
        User u = new User(); u.setId(7L);
        when(users.findByShareToken(TOKEN)).thenReturn(Optional.of(u));
        Video v = new Video();
        v.setFilePath("/home/wezume/htdocs/wezume.in/uploads/videos/compressed_user7_abc123_1700000000000.mp4");
        when(videos.findTopByUserIdOrderByIdDesc(7L)).thenReturn(Optional.of(v));
        String url = ReflectionTestUtils.invokeMethod(c, "streamUrl", TOKEN);   // "/api/v/<t>/video?e=..&s=.."
        exp = Long.parseLong(url.replaceAll(".*e=(\\d+)&s=.*", "$1"));
        sig = url.replaceAll(".*&s=", "");
    }

    private ResponseEntity<Void> call(String token, long e, String s) {
        return c.stream(token, e, s, new MockHttpServletRequest());
    }

    @Test void validAddressHandsOverToNginx() {
        ResponseEntity<Void> r = call(TOKEN, exp, sig);
        assertEquals(200, r.getStatusCode().value());
        assertEquals("/protected-videos/compressed_user7_abc123_1700000000000.mp4", r.getHeaders().getFirst("X-Accel-Redirect"));
    }

    @Test void tamperedSignatureIsRefused() { assertEquals(403, call(TOKEN, exp, sig.substring(1) + "0").getStatusCode().value()); }

    @Test void changedExpiryIsRefused() { assertEquals(403, call(TOKEN, exp + 1000, sig).getStatusCode().value()); }

    @Test void otherTokenCannotReuseSignature() { assertEquals(403, call("ZzZzZzZz9999", exp, sig).getStatusCode().value()); }

    @Test void expiredAddressIsRefused() {
        long past = System.currentTimeMillis() - 1000;
        String url = ReflectionTestUtils.invokeMethod(c, "streamUrl", TOKEN);
        String oldSig = ReflectionTestUtils.invokeMethod(c, "sign", TOKEN, past);
        assertEquals(403, call(TOKEN, past, oldSig).getStatusCode().value());
        assertTrue(url.contains("e="));
    }

    @Test void unknownVideoFileNameIsNotServed() {
        Video bad = new Video();
        bad.setFilePath("/x/../../etc/passwd");
        when(videos.findTopByUserIdOrderByIdDesc(7L)).thenReturn(Optional.of(bad));
        assertEquals(404, call(TOKEN, exp, sig).getStatusCode().value());
    }

    @Test void addressNeverContainsFileName() {
        String url = ReflectionTestUtils.invokeMethod(c, "streamUrl", TOKEN);
        assertTrue(!url.contains("compressed_") && !url.contains(".mp4"));
    }
}
