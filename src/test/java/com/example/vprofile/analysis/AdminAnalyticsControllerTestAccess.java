package com.example.vprofile.analysis;

/** Lets tests in other packages reach the package-private industry mapping. */
public final class AdminAnalyticsControllerTestAccess {
    private AdminAnalyticsControllerTestAccess() {
    }

    public static String industryLabel(String raw) {
        return AdminAnalyticsController.industryLabel(raw);
    }
}
