package com.example.vprofile.cohort;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/**
 * A class/cohort code created by a placement cell, e.g. VIT-CSE-26
 * (college prefix - 3-letter specialisation tag - 2-digit passing-out year).
 * Students join with it; the code carries college, program, branch and batch.
 */
@Entity
public class CohortCode {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 12)
    private String code;

    @Column(name = "placement_id", nullable = false)
    private Long placementId;

    // Engineering | MBA | Masters | UG (same values as the student profile's Education)
    @Column(nullable = false)
    private String program;

    @Column(nullable = false, length = 3)
    private String tag;

    @Column(name = "batch_year", nullable = false)
    private Integer batchYear;

    // Set to false (0) in the DB to close a code early.
    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public Long getPlacementId() { return placementId; }
    public void setPlacementId(Long placementId) { this.placementId = placementId; }
    public String getProgram() { return program; }
    public void setProgram(String program) { this.program = program; }
    public String getTag() { return tag; }
    public void setTag(String tag) { this.tag = tag; }
    public Integer getBatchYear() { return batchYear; }
    public void setBatchYear(Integer batchYear) { this.batchYear = batchYear; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
