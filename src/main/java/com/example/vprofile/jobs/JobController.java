package com.example.vprofile.jobs;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.vprofile.common.AdminAccess;

@RestController
@RequestMapping("/api/jobs")
public class JobController {

    @Autowired
    private JobService jobService;

    @GetMapping
    public ResponseEntity<List<Job>> getAllJobs() {
        return ResponseEntity.ok(jobService.getAllJobs());
    }

    @PostMapping("/add")
    public ResponseEntity<?> addJob(@RequestBody Job job) {
        if (!AdminAccess.isAdmin()) {
            return AdminAccess.forbidden();
        }
        return ResponseEntity.ok(jobService.addJob(job));
    }

    @PutMapping("/edit/{id}")
    public ResponseEntity<?> editJob(@PathVariable Long id, @RequestBody Map<String, String> payload) {
        if (!AdminAccess.isAdmin()) {
            return AdminAccess.forbidden();
        }
        String field = payload.get("field");
        String value = payload.get("value");
        try {
            return ResponseEntity.ok(jobService.updateJobField(id, field, value));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<?> deleteJob(@PathVariable Long id) {
        if (!AdminAccess.isAdmin()) {
            return AdminAccess.forbidden();
        }
        jobService.deleteJob(id);
        return ResponseEntity.noContent().build();
    }
}
