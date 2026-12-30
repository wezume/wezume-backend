package com.example.vprofile.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import com.example.vprofile.analysis.AdminAnalyticsControllerTestAccess;

class RoleClassifierTest {

    @Test
    void mostMentionedWins() {
        assertEquals("SALES_MARKETING", RoleClassifier.classify(
                "I did my MBA in finance. I worked in sales for two years and hit every sales target in marketing."));
    }

    @Test
    void tieGoesToFirstMentioned() {
        assertEquals("HR", RoleClassifier.classify("I handled HR and then operations."));
        assertEquals("OPERATIONS", RoleClassifier.classify("I handled operations and then HR."));
    }

    @Test
    void degreePhrasesDoNotCountAsEngineering() {
        assertEquals("FINANCE", RoleClassifier.classify(
                "I am pursuing mechanical engineering, B.Tech final year, and I want a career in finance."));
        assertEquals("OTHERS", RoleClassifier.classify("I am an engineering student from Chennai."));
        assertEquals("ENGINEERING", RoleClassifier.classify("I work as a site engineer on civil projects."));
    }

    @Test
    void softwareEngineerIsTech() {
        assertEquals("TECH", RoleClassifier.classify("I am a software engineer with two years of experience."));
    }

    @Test
    void wordsInsideOtherWordsDoNotCount() {
        // "technical" is not "tech", "hr" inside "three" is not HR, "recruiters" is not HR
        assertEquals("OTHERS", RoleClassifier.classify("Dear recruiters, I have three technical certificates."));
    }

    @Test
    void emptyTranscriptHasNoRole() {
        assertNull(RoleClassifier.classify(null));
        assertNull(RoleClassifier.classify("  "));
    }

    @Test
    void industriesFoldIntoProfileChips() {
        assertEquals("BFSI", AdminAnalyticsControllerTestAccess.industryLabel("Banking & Finance"));
        assertEquals("BFSI", AdminAnalyticsControllerTestAccess.industryLabel("BFSI (BANKING, FINANCIAL SERVICE & INSURANCE)"));
        assertEquals("IT/ITES", AdminAnalyticsControllerTestAccess.industryLabel("Information Technology (IT)"));
        assertEquals("IT/ITES", AdminAnalyticsControllerTestAccess.industryLabel("IT/ITES, STARTUPS"));
        assertEquals("Others", AdminAnalyticsControllerTestAccess.industryLabel(""));
        assertEquals("Others", AdminAnalyticsControllerTestAccess.industryLabel("Management"));
    }
}
