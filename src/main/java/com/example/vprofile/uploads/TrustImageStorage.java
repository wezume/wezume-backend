package com.example.vprofile.uploads;

import java.io.File;

public final class TrustImageStorage {

    static final String UPLOAD_DIR = "uploads/trustimages/";
    static final String PUBLIC_BASE_URL = "https://wezume.in/uploads/trustimages/";

    private TrustImageStorage() {
    }

    // Only deletes files this endpoint actually wrote. Seeded tiles point at
    // the frontend's own /assets/homepage-trust-sections/* static files,
    // which this backend doesn't own and must never touch.
    public static void deleteIfOwned(String url) {
        if (url == null || !url.startsWith(PUBLIC_BASE_URL)) {
            return;
        }
        String fileName = url.substring(PUBLIC_BASE_URL.length());
        if (fileName.isBlank() || fileName.contains("/") || fileName.contains("..")) {
            return;
        }
        new File(UPLOAD_DIR + fileName).delete();
    }
}
