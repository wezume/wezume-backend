package com.example.vprofile.successstories;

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
@RequestMapping("/api/success-stories")
public class SuccessStoryController {

    @Autowired
    private SuccessStoryService successStoryService;

    @GetMapping
    public ResponseEntity<List<SuccessStory>> getAll() {
        return ResponseEntity.ok(successStoryService.getAll());
    }

    @PostMapping("/add")
    public ResponseEntity<?> add(@RequestBody SuccessStory story) {
        if (!AdminAccess.isAdmin()) {
            return AdminAccess.forbidden();
        }
        return ResponseEntity.ok(successStoryService.add(story));
    }

    @PutMapping("/edit/{id}")
    public ResponseEntity<?> edit(@PathVariable Long id, @RequestBody Map<String, String> payload) {
        if (!AdminAccess.isAdmin()) {
            return AdminAccess.forbidden();
        }
        try {
            return ResponseEntity.ok(successStoryService.updateField(id, payload.get("field"), payload.get("value")));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id) {
        if (!AdminAccess.isAdmin()) {
            return AdminAccess.forbidden();
        }
        successStoryService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
