package com.example.vprofile.common;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Works out a person's function from what they said in their video.
 *
 * The function mentioned most often wins; on a tie, the one mentioned first. Degree phrases
 * ("B.Tech", "engineering student", "pursuing engineering") are removed first, because they
 * describe the degree, not the job (the degree has its own field). Nothing matched: OTHERS.
 */
public final class RoleClassifier {

    public static final String OTHERS = "OTHERS";

    private static final int F = Pattern.CASE_INSENSITIVE;

    private static final Pattern DEGREE = Pattern.compile(
            "\\b(b\\.\\s?tech|m\\.\\s?tech|btech|mtech|b\\.e\\.?|bachelors? (of|in) engineering"
            + "|engineering (student|college|graduate|degree|background|course|stream)"
            + "|(pursuing|studying|completed|doing|did|finished|degree in|graduated in|graduation in|bachelors? in)"
            + "( my| an| a| the)?( [a-z]+){0,3} engineering)\\b", F);

    // "software engineer" is a tech job, not engineering
    private static final Pattern SOFTWARE_ENGINEER = Pattern.compile("\\bsoftware engineer(s|ing)?\\b", F);

    // Order = chart order. Patterns are matched on whole words.
    private static final Map<String, Pattern> ROLES = new LinkedHashMap<>();
    static {
        ROLES.put("FINANCE", Pattern.compile(
                "\\b(finance|financial|accounting|accountant|accounts|audit|auditing|banking|chartered accountant|investment|investments|taxation)\\b", F));
        ROLES.put("TECH", Pattern.compile(
                "\\b(software|developer|developers|coding|programming|programmer|it (sector|company|industry|field)|information technology"
                + "|data science|data analyst|data analytics|web development|app development|full stack|frontend|backend"
                + "|python|java|machine learning|cloud computing)\\b", F));
        ROLES.put("SALES_MARKETING", Pattern.compile(
                "\\b(sales|selling|marketing|business development|branding|seo|advertising)\\b", F));
        // not "recruiter": pitches often address "dear recruiters"
        ROLES.put("HR", Pattern.compile(
                "\\b(hr|human resource|human resources|recruitment|talent acquisition|payroll)\\b", F));
        ROLES.put("OPERATIONS", Pattern.compile(
                "\\b(operation|operations|supply chain|logistics|procurement)\\b", F));
        ROLES.put("ENGINEERING", Pattern.compile(
                "\\b(engineer|engineers|engineering|mechanical|civil|electrical|electronics)\\b", F));
    }

    private RoleClassifier() {
    }

    public static String classify(String transcript) {
        if (transcript == null || transcript.isBlank()) return null;
        String text = DEGREE.matcher(transcript).replaceAll(" ");
        text = SOFTWARE_ENGINEER.matcher(text).replaceAll("software");

        String best = OTHERS;
        int bestCount = 0;
        int bestFirst = Integer.MAX_VALUE;
        for (Map.Entry<String, Pattern> e : ROLES.entrySet()) {
            Matcher m = e.getValue().matcher(text);
            int count = 0;
            int first = -1;
            while (m.find()) {
                if (first < 0) first = m.start();
                count++;
            }
            if (count > bestCount || (count == bestCount && count > 0 && first < bestFirst)) {
                best = e.getKey();
                bestCount = count;
                bestFirst = first;
            }
        }
        return best;
    }
}
