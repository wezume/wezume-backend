package com.example.vprofile.videofolder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.vprofile.common.RoleClassifier;
import com.example.vprofile.logincredentials.User;
import com.example.vprofile.logincredentials.UserRepository;

/**
 * "Watch top pitches like yours" on the dashboard: 3 random picks from the 20 best-scored videos,
 * first from people in the same field (from what they said in their video), then the same degree,
 * then anyone. Own video and videos the viewer may not see are left out.
 */
@RestController
public class SuggestedVideosController {

    private static final int PICKS = 3;
    private static final int POOL = 20;

    private static final String BASE =
            "SELECT v.id, v.user_id, v.url, v.thumbnailurl, u.first_name, u.profilepicurl "
            + "FROM video v JOIN user u ON u.id = v.user_id "
            + "JOIN (SELECT video_id, MAX(total_score) s FROM total_score GROUP BY video_id) t ON t.video_id = v.id "
            + "WHERE v.processing_status = 'READY' AND v.thumbnailurl IS NOT NULL "
            + "AND v.user_id <> :me AND v.user_id NOT IN (:hidden) AND v.id NOT IN (:taken) ";

    @Autowired private NamedParameterJdbcTemplate jdbc;
    @Autowired private UserRepository userRepository;
    @Autowired private VideoRepository videoRepository;
    @Autowired private VideoVisibility videoVisibility;

    @GetMapping("/api/videos/suggested")
    public ResponseEntity<List<Map<String, Object>>> suggested() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        Optional<User> me = userRepository.findByEmail(email);
        if (me.isEmpty()) return ResponseEntity.ok(List.of());

        Long myId = me.get().getId();
        String myRole = videoRepository.findTopByUserIdOrderByIdDesc(myId).map(Video::getRoleCategory).orElse(null);
        String myDegree = me.get().getEducation();

        MapSqlParameterSource p = new MapSqlParameterSource()
                .addValue("me", myId)
                .addValue("hidden", videoVisibility.hiddenUserIds());
        List<Long> taken = new ArrayList<>(List.of(-1L));
        List<Map<String, Object>> picks = new ArrayList<>();

        if (myRole != null && !RoleClassifier.OTHERS.equals(myRole)) {
            fill(picks, taken, p, "AND v.role_category = :role ", "role", myRole, "Same field as you");
        }
        if (myDegree != null && !myDegree.isBlank()) {
            fill(picks, taken, p, "AND u.education = :degree ", "degree", myDegree, "Same degree as you");
        }
        fill(picks, taken, p, "", null, null, "Top rated");
        return ResponseEntity.ok(picks);
    }

    // Adds random picks from the top-scored pool of one tier until there are PICKS.
    private void fill(List<Map<String, Object>> picks, List<Long> taken, MapSqlParameterSource p,
                      String where, String key, String value, String reason) {
        if (picks.size() >= PICKS) return;
        if (key != null) p.addValue(key, value);
        p.addValue("taken", taken);
        List<Map<String, Object>> pool = new ArrayList<>(jdbc.queryForList(
                BASE + where + "ORDER BY t.s DESC LIMIT " + POOL, p));
        Collections.shuffle(pool);
        for (Map<String, Object> row : pool) {
            if (picks.size() >= PICKS) return;
            Map<String, Object> v = new HashMap<>();
            v.put("id", row.get("id"));
            v.put("userId", row.get("user_id"));
            v.put("videoUrl", row.get("url"));
            v.put("thumbnail", row.get("thumbnailurl"));
            v.put("firstName", row.get("first_name"));
            v.put("profilePic", row.get("profilepicurl"));
            v.put("reason", reason);
            picks.add(v);
            taken.add(((Number) row.get("id")).longValue());
        }
    }
}
