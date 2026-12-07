package com.example.vprofile.sharing;

import java.security.SecureRandom;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.vprofile.logincredentials.User;
import com.example.vprofile.logincredentials.UserRepository;
import com.example.vprofile.videofolder.Video;
import com.example.vprofile.videofolder.VideoRepository;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Public, browser-playable page for a candidate's video resume.
 *
 *  - /api/v/{token}        : the page. The token is random and belongs to the USER, so a
 *                            shared link keeps working after the candidate re-records.
 *  - /api/users/share?...  : legacy links already shared (they contain the numeric video id).
 *                            They are redirected to the token page. Nothing from the link
 *                            is ever written into the response, so it cannot inject script.
 *
 * The AI score is deliberately NOT shown here: it is for recruiters only.
 */
@RestController
public class SharePageController {

    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";
    private static final int TOKEN_LENGTH = 12;
    private static final Pattern TOKEN_PATTERN = Pattern.compile("[A-Za-z0-9]{8,32}");
    private static final Pattern TRAILING_ID = Pattern.compile("(\\d{1,12})/?$");

    private static final String PLAY_STORE = "https://play.google.com/store/apps/details?id=com.vprofile";
    private static final String APP_STORE = "https://apps.apple.com/in/app/wezume/id6740565222";
    private static final String RECRUITER_LOGIN = "https://wezume.com/login";
    private static final String LOGO = "https://wezume.in/uploads/videos/thumbnails/circle.png";

    // Light brute-force guard on the public page: 60 requests / minute / client.
    private static final int MAX_PER_MINUTE = 60;
    private final Map<String, long[]> hits = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    @Autowired private UserRepository userRepository;
    @Autowired private VideoRepository videoRepository;

    @Value("${app.base-url}")
    private String baseUrl;

    /**
     * Used by the Android/iOS share buttons (logged-in users): returns the short, hard-to-guess
     * link for a video, so the shared message no longer contains the raw file URL or the video id.
     */
    @GetMapping("/api/share/video/{videoId}")
    public ResponseEntity<Map<String, String>> shareLink(@PathVariable Long videoId) {
        Optional<Video> video = videoRepository.findById(videoId);
        if (video.isEmpty() || video.get().getUserId() == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
        Optional<User> owner = userRepository.findById(video.get().getUserId());
        if (owner.isEmpty()) return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        return ResponseEntity.ok(Map.of("url", baseUrl + "/api/v/" + tokenFor(owner.get())));
    }

    @GetMapping("/api/users/share")
    public ResponseEntity<String> legacyShare(@RequestParam(required = false) String target,
                                              HttpServletRequest request) {
        if (limited(request)) return tooMany();
        Matcher m = TRAILING_ID.matcher(target == null ? "" : target.trim());
        if (m.find()) {
            Optional<Video> video = videoRepository.findById(Long.parseLong(m.group(1)));
            if (video.isPresent() && video.get().getUserId() != null) {
                Optional<User> user = userRepository.findById(video.get().getUserId());
                if (user.isPresent()) {
                    return ResponseEntity.status(HttpStatus.FOUND)
                            .header(HttpHeaders.LOCATION, "/api/v/" + tokenFor(user.get()))
                            .header("Referrer-Policy", "no-referrer")
                            .build();
                }
            }
        }
        return unavailable();
    }

    @GetMapping("/api/v/{token}")
    public ResponseEntity<String> page(@PathVariable String token, HttpServletRequest request) {
        if (limited(request)) return tooMany();
        if (!TOKEN_PATTERN.matcher(token).matches()) return unavailable();

        Optional<User> user = userRepository.findByShareToken(token);
        if (user.isEmpty()) return unavailable();

        Optional<Video> video = videoRepository.findTopByUserIdOrderByIdDesc(user.get().getId());
        String url = video.map(Video::getUrl).orElse(null);
        if (url == null || !url.startsWith("https://")) {
            return html(HttpStatus.OK, shell("Video resume", "",
                    "<p class='note'>This video is still being prepared. Please check back in a few minutes.</p>"));
        }

        String first = user.get().getFirstName();
        String name = (first == null || first.isBlank()) ? "A Wezume candidate" : first.trim();
        String poster = video.get().getThumbnailUrl();
        String posterAttr = (poster != null && poster.startsWith("https://")) ? " poster='" + esc(poster) + "'" : "";

        String head = "<meta property='og:title' content='" + esc(name) + "&#39;s video resume on Wezume'>"
                + "<meta property='og:description' content='Watch this AI-assessed video resume.'>"
                + "<meta property='og:type' content='video.other'>"
                + (posterAttr.isEmpty() ? "" : "<meta property='og:image' content='" + esc(poster) + "'>");

        String body = "<h1>" + esc(name) + "&#39;s video resume</h1>"
                + "<video controls playsinline preload='metadata' controlsList='nodownload noremoteplayback'"
                + " disablePictureInPicture oncontextmenu='return false'" + posterAttr
                + " src='" + esc(url) + "'></video>"
                + "<a id='score' class='lock' href='" + RECRUITER_LOGIN + "'"
                + " data-app='app://api/videos/user/" + esc(url) + "/" + video.get().getId() + "'"
                + " data-play='" + PLAY_STORE + "' data-ios='" + APP_STORE + "' data-web='" + RECRUITER_LOGIN + "'>"
                + "&#128274; Recruiter? View the AI score</a>"
                + "<div id='sheet' class='sheet' hidden><div class='card'>"
                + "<b>View AI score</b><p>Recruiters can see the score in the Wezume app or after signing in on the web.</p>"
                + "<a id='openapp' class='btn' href='#'>Open in Wezume app</a>"
                + "<a class='btn alt' href='" + RECRUITER_LOGIN + "'>Sign in on web</a>"
                + "<a id='close' class='x' href='#'>Cancel</a></div></div>"
                + footer();

        return html(HttpStatus.OK, shell(name + "'s video resume", head, body));
    }

    // ---------------------------------------------------------------- helpers

    /** Returns the user's share token, creating it on first use (only the new column is written). */
    private String tokenFor(User user) {
        if (user.getShareToken() != null) return user.getShareToken();
        for (int i = 0; i < 5; i++) {
            StringBuilder sb = new StringBuilder();
            for (int j = 0; j < TOKEN_LENGTH; j++) sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
            String token = sb.toString();
            try {
                if (userRepository.setShareTokenIfAbsent(user.getId(), token) == 1) return token;
            } catch (RuntimeException collision) {
                // astronomically unlikely duplicate token: try another
            }
            String existing = userRepository.findShareTokenById(user.getId()); // set concurrently by another request
            if (existing != null) return existing;
        }
        throw new IllegalStateException("Could not create share token");
    }

    private boolean limited(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        String ip = (xff != null && !xff.isBlank())
                ? xff.substring(xff.lastIndexOf(',') + 1).trim()   // last hop = added by our nginx
                : request.getRemoteAddr();
        long now = System.currentTimeMillis();
        long[] w = hits.compute(ip, (k, v) -> (v == null || now - v[0] > 60_000L) ? new long[] { now, 1 } : new long[] { v[0], v[1] + 1 });
        if (hits.size() > 10_000) hits.values().removeIf(v -> now - v[0] > 60_000L);
        return w[1] > MAX_PER_MINUTE;
    }

    private ResponseEntity<String> tooMany() {
        return html(HttpStatus.TOO_MANY_REQUESTS, shell("Slow down", "", "<p class='note'>Too many requests. Please try again in a minute.</p>"));
    }

    private ResponseEntity<String> unavailable() {
        return html(HttpStatus.NOT_FOUND, shell("Video unavailable", "",
                "<p class='note'>This video is no longer available.</p>" + footer()));
    }

    private static String footer() {
        return "<div class='foot'>Get your own AI-assessed video resume &mdash; free"
                + "<div><a href='" + PLAY_STORE + "'>Google Play</a> &middot; <a href='" + APP_STORE + "'>App Store</a></div></div>";
    }

    private ResponseEntity<String> html(HttpStatus status, String body) {
        return ResponseEntity.status(status)
                .contentType(MediaType.TEXT_HTML)
                .header("X-Robots-Tag", "noindex, nofollow")
                .header("Referrer-Policy", "no-referrer")          // the token is in the URL: never leak it onward
                .header("Cache-Control", "no-store")
                .header("X-Content-Type-Options", "nosniff")
                .header("Content-Security-Policy",
                        "default-src 'none'; img-src https:; media-src https:; style-src 'unsafe-inline'; "
                        + "script-src 'unsafe-inline'; base-uri 'none'; form-action 'none'; frame-ancestors 'none'")
                .body(body);
    }

    private static String shell(String title, String head, String body) {
        return "<!doctype html><html lang='en'><head><meta charset='utf-8'>"
                + "<meta name='viewport' content='width=device-width,initial-scale=1'>"
                + "<meta name='robots' content='noindex,nofollow'><meta name='referrer' content='no-referrer'>"
                + "<title>" + esc(title) + " | Wezume</title>" + head
                + "<style>body{margin:0;background:#0f1b2d;color:#fff;font-family:-apple-system,Segoe UI,Roboto,sans-serif;text-align:center}"
                + ".top{padding:14px;background:#4a90e2}.top img{width:34px;height:34px;border-radius:50%;vertical-align:middle;margin-right:8px}"
                + ".top b{font-size:20px;vertical-align:middle}main{max-width:480px;margin:0 auto;padding:16px}"
                + "h1{font-size:20px;margin:10px 0 14px}video{width:100%;max-height:75vh;background:#000;border-radius:12px}"
                + ".lock{display:block;margin:16px 0;padding:12px;border-radius:10px;background:#1e3350;color:#9fd0ff;text-decoration:none}"
                + ".sheet{position:fixed;inset:0;background:rgba(0,0,0,.6);display:flex;align-items:flex-end;justify-content:center}.sheet[hidden]{display:none}.card{background:#16263f;width:100%;max-width:480px;border-radius:16px 16px 0 0;padding:20px}.card p{color:#b8c7dc;font-size:14px}.btn{display:block;margin:10px 0;padding:13px;border-radius:10px;background:#4a90e2;color:#fff;text-decoration:none;font-weight:600}.btn.alt{background:#1e3350;color:#9fd0ff}.x{color:#b8c7dc;font-size:14px}.note{margin:60px 0;font-size:18px}.foot{margin-top:28px;font-size:14px;color:#b8c7dc}.foot a{color:#9fd0ff}</style>"
                + "</head><body><div class='top'><img src='" + LOGO + "' alt=''><b>Wezume</b></div><main>" + body + "</main>"
                + "<script>document.addEventListener('contextmenu',function(e){e.preventDefault()});var sc=document.getElementById('score');if(sc){var mob=/Android|iPhone|iPad|iPod/i.test(navigator.userAgent),sh=document.getElementById('sheet');sc.addEventListener('click',function(e){if(!mob)return;e.preventDefault();sh.hidden=false});document.getElementById('close').addEventListener('click',function(e){e.preventDefault();sh.hidden=true});document.getElementById('openapp').addEventListener('click',function(e){e.preventDefault();var store=/iPhone|iPad|iPod/i.test(navigator.userAgent)?sc.dataset.ios:sc.dataset.play;location.href=sc.dataset.app;setTimeout(function(){if(!document.hidden)location.href=store},1800)})}</script></body></html>";
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
