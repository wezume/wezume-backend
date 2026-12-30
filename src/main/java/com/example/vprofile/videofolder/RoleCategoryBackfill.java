package com.example.vprofile.videofolder;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import com.example.vprofile.common.RoleClassifier;

/**
 * At startup, fills role_category for videos whose transcript came before the column existed.
 * Writes only that column, only where it is still empty, so it is safe to run on every start
 * (after the first run it finds nothing to do).
 */
@Component
public class RoleCategoryBackfill implements ApplicationRunner {

    @Autowired
    private JdbcTemplate jdbc;

    @Override
    public void run(ApplicationArguments args) {
        try {
            List<Object[]> updates = new ArrayList<>();
            jdbc.query("SELECT id, transcription FROM video WHERE role_category IS NULL "
                    + "AND transcription IS NOT NULL AND transcription <> ''", rs -> {
                updates.add(new Object[] { RoleClassifier.classify(rs.getString("transcription")), rs.getLong("id") });
            });
            if (!updates.isEmpty()) {
                jdbc.batchUpdate("UPDATE video SET role_category = ? WHERE id = ? AND role_category IS NULL", updates);
            }
            System.out.println("RoleCategoryBackfill: filled " + updates.size() + " videos");
        } catch (Exception e) {
            // Never block startup over analytics data
            System.err.println("RoleCategoryBackfill failed: " + e.getMessage());
        }
    }
}
