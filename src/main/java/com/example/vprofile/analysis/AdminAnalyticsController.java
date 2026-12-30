package com.example.vprofile.analysis;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.vprofile.common.AdminAccess;

/**
 * Everything the admin analytics screen shows, in one call (pitch@wezume.com only).
 * Each chart is a small GROUP BY in the database, so the response stays tiny.
 */
@RestController
public class AdminAnalyticsController {

    private static final Map<String, String> ROLE_LABELS = new LinkedHashMap<>();
    static {
        ROLE_LABELS.put("FINANCE", "Finance");
        ROLE_LABELS.put("TECH", "Tech");
        ROLE_LABELS.put("SALES_MARKETING", "Sales & Marketing");
        ROLE_LABELS.put("HR", "HR");
        ROLE_LABELS.put("OPERATIONS", "Operations");
        ROLE_LABELS.put("ENGINEERING", "Engineering");
        ROLE_LABELS.put("OTHERS", "Others");
    }

    private static final Map<String, String> DEGREE_LABELS = Map.of(
            "ENGINEERING", "Engineering", "MBA", "MBA", "MASTERS", "Masters", "UG", "UG");

    // Old free-text industries folded into the profile screen's chips.
    private static final Map<String, String> INDUSTRY = new LinkedHashMap<>();
    static {
        put("IT/ITES", "IT/ITES", "INFORMATION TECHNOLOGY (IT)", "TELECOMMUNICATIONS");
        put("Media", "MEDIA & ENTERTAINMENT", "ADVERTISING & MARKETING", "ADVERTISING AND MARKETING", "ARTS & DESIGN");
        put("Hospitality", "HOSPITALITY");
        put("Transport", "TRANSPORT & AVIATION");
        put("Real Estate", "REAL ESTATE, INFRASTRUCTURE & CONSTRUCTION", "CONSTRUCTION", "ARCHITECTURE");
        put("Healthcare", "HEALTHCARE & LIFE SCIENCE", "HEALTHCARE", "BIOTECHNOLOGY");
        put("BFSI", "BFSI (BANKING, FINANCIAL SERVICE & INSURANCE)", "BANKING & FINANCE");
        put("Education", "EDUCATION & EDTECH", "EDUCATION");
        put("Startups", "STARTUPS");
        put("Manufacturing", "MANUFACTURING & LOGISTICS", "MANUFACTURING", "LOGISTICS & SUPPLY CHAIN", "TEXTILES", "ENERGY");
        put("Retail", "CONSUMER GOODS, RETAIL & E-COMMERS", "E-COMMERCE", "CONSUMER GOODS", "RETAIL");
    }

    private static void put(String label, String... raw) {
        for (String r : raw) INDUSTRY.put(r, label);
    }

    @Autowired
    private JdbcTemplate jdbc;

    @GetMapping("/api/admin/analytics")
    public ResponseEntity<?> analytics() {
        if (!AdminAccess.isAdmin()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "Admin only."));
        }

        Map<String, Object> totals = new LinkedHashMap<>();
        totals.put("users", count("SELECT COUNT(*) FROM user"));
        totals.put("videos", count("SELECT COUNT(*) FROM video"));
        totals.put("recruiters", count("SELECT COUNT(*) FROM user WHERE job_option IN ('Employer','Investor')"));
        totals.put("placementCells", count("SELECT COUNT(*) FROM placement_login"));
        totals.put("privateVideos", count("SELECT COUNT(*) FROM user WHERE video_private = 1"));
        totals.put("signupsThisWeek", count("SELECT COUNT(*) FROM user WHERE created_at >= NOW() - INTERVAL 7 DAY"));

        Map<String, Object> charts = new LinkedHashMap<>();
        charts.put("userType", grouped("SELECT job_option k, COUNT(*) c FROM user GROUP BY job_option",
                k -> k == null || k.isBlank() ? "Others" : k));
        charts.put("degree", grouped("SELECT education k, COUNT(*) c FROM user GROUP BY education",
                k -> k == null ? "Others" : DEGREE_LABELS.getOrDefault(k.trim().toUpperCase(), "Others")));
        charts.put("role", grouped(
                "SELECT role_category k, COUNT(*) c FROM video WHERE transcription IS NOT NULL AND transcription <> '' GROUP BY role_category",
                k -> k == null ? "Others" : ROLE_LABELS.getOrDefault(k, "Others")));
        charts.put("industry", grouped("SELECT industry k, COUNT(*) c FROM user GROUP BY industry",
                AdminAnalyticsController::industryLabel));
        charts.put("videoStatus", grouped("SELECT processing_status k, COUNT(*) c FROM video GROUP BY processing_status",
                k -> k == null ? "Older (before AI)" : switch (k) {
                    case "READY" -> "Ready";
                    case "PROCESSING", "SCORING" -> "Processing";
                    default -> "Error";
                }));

        List<Map<String, Object>> topActive = jdbc.queryForList(
                "SELECT name, job_option AS jobOption, total_active_time AS activeTime FROM user_activity "
                + "WHERE last_active_time >= NOW() - INTERVAL 7 DAY ORDER BY TIME_TO_SEC(total_active_time) DESC LIMIT 5");

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("totals", totals);
        body.put("charts", charts);
        body.put("topActive", topActive);
        return ResponseEntity.ok(body);
    }

    static String industryLabel(String raw) {
        if (raw == null || raw.isBlank()) return "Others";
        String v = raw.trim().toUpperCase();
        String label = INDUSTRY.get(v);
        if (label == null && v.contains(",")) label = INDUSTRY.get(v.substring(0, v.indexOf(',')).trim());
        return label == null ? "Others" : label;
    }

    private long count(String sql) {
        Long n = jdbc.queryForObject(sql, Long.class);
        return n == null ? 0 : n;
    }

    // Runs "SELECT k, c ... GROUP BY", folds keys into labels, returns [{label, count}] largest first.
    private List<Map<String, Object>> grouped(String sql, java.util.function.Function<String, String> label) {
        Map<String, Long> sums = new LinkedHashMap<>();
        jdbc.query(sql, rs -> {
            sums.merge(label.apply(rs.getString("k")), rs.getLong("c"), Long::sum);
        });
        List<Map<String, Object>> out = new ArrayList<>();
        sums.entrySet().stream()
                .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
                .forEach(e -> out.add(Map.of("label", e.getKey(), "count", e.getValue())));
        return out;
    }
}
