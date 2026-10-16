package com.example.vprofile.partners;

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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.vprofile.common.AdminAccess;

@RestController
@RequestMapping("/api/partners")
public class PartnerController {

    @Autowired
    private PartnerService partnerService;

    @GetMapping
    public ResponseEntity<List<Partner>> getByType(@RequestParam("type") PartnerType type) {
        return ResponseEntity.ok(partnerService.getByType(type));
    }

    @PostMapping("/add")
    public ResponseEntity<?> add(@RequestBody Partner partner) {
        if (!AdminAccess.isAdmin()) {
            return AdminAccess.forbidden();
        }
        return ResponseEntity.ok(partnerService.add(partner));
    }

    @PutMapping("/edit/{id}")
    public ResponseEntity<?> edit(@PathVariable Long id, @RequestBody Map<String, String> payload) {
        if (!AdminAccess.isAdmin()) {
            return AdminAccess.forbidden();
        }
        try {
            return ResponseEntity.ok(partnerService.updateField(id, payload.get("field"), payload.get("value")));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id) {
        if (!AdminAccess.isAdmin()) {
            return AdminAccess.forbidden();
        }
        partnerService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
