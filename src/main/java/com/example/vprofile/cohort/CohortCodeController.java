package com.example.vprofile.cohort;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.vprofile.logincredentials.UserRepository;
import com.example.vprofile.placementLogin.PlacementLogin;
import com.example.vprofile.placementLogin.PlacementRepository;

@RestController
@RequestMapping("/api/cohort")
public class CohortCodeController {

    private static final Pattern THREE_LETTERS = Pattern.compile("^[A-Z]{3}$");
    private static final Set<String> PROGRAMS = Set.of("Engineering", "MBA", "Masters", "UG");

    @Autowired
    private CohortCodeRepository cohortRepository;
    @Autowired
    private CohortCodeService cohortService;
    @Autowired
    private PlacementRepository placementRepository;
    @Autowired
    private UserRepository userRepository;

    /** The logged-in placement account (college is always taken from the token, never the request). */
    private Optional<PlacementLogin> currentPlacement() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return placementRepository.findByEmail(email);
    }

    private static ResponseEntity<Map<String, Object>> msg(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("message", message));
    }

    /** Public: lets a student preview a code before saving ("VIT - Engineering - CSE - 2026"). */
    @GetMapping("/check")
    public ResponseEntity<Map<String, Object>> check(@RequestParam("code") String code) {
        Map<String, Object> out = new HashMap<>();
        Optional<CohortCode> found = cohortService.find(code);
        if (found.isEmpty()) {
            out.put("valid", false);
            out.put("message", "Invalid college code.");
            return ResponseEntity.ok(out);
        }
        CohortCode c = found.get();
        if (!cohortService.isOpen(c)) {
            out.put("valid", false);
            out.put("message", CohortCodeService.CLOSED_MESSAGE);
            return ResponseEntity.ok(out);
        }
        String college = placementRepository.findById(c.getPlacementId()).map(PlacementLogin::getCollege).orElse("");
        out.put("valid", true);
        out.put("code", c.getCode());
        out.put("college", college == null ? "" : college.trim());
        out.put("program", c.getProgram());
        out.put("branch", c.getTag());
        out.put("batchYear", c.getBatchYear());
        return ResponseEntity.ok(out);
    }

    /** Placement: is this 3-letter college prefix free? */
    @GetMapping("/prefix-available")
    public ResponseEntity<Map<String, Object>> prefixAvailable(@RequestParam("code") String code) {
        Optional<PlacementLogin> me = currentPlacement();
        if (me.isEmpty()) {
            return msg(HttpStatus.FORBIDDEN, "Only placement accounts can do this.");
        }
        String prefix = CohortCodeService.normalize(code);
        if (!THREE_LETTERS.matcher(prefix).matches()) {
            return ResponseEntity.ok(Map.of("available", false, "message", "Use exactly 3 letters (A-Z)."));
        }
        boolean taken = placementRepository.existsByCollegeCodeAndIdNot(prefix, me.get().getId());
        return ResponseEntity.ok(Map.of("available", !taken,
                "message", taken ? "Already taken, choose another." : "Available"));
    }

    /** Placement: college info plus all of this account's codes with student counts. */
    @GetMapping("/codes")
    public ResponseEntity<Map<String, Object>> myCodes() {
        Optional<PlacementLogin> me = currentPlacement();
        if (me.isEmpty()) {
            return msg(HttpStatus.FORBIDDEN, "Only placement accounts can do this.");
        }
        PlacementLogin p = me.get();
        List<Map<String, Object>> rows = new ArrayList<>();
        for (CohortCode c : cohortService.codesOf(p.getId())) {
            Map<String, Object> r = new HashMap<>();
            r.put("id", c.getId());
            r.put("code", c.getCode());
            r.put("program", c.getProgram());
            r.put("branch", c.getTag());
            r.put("batchYear", c.getBatchYear());
            r.put("students", userRepository.countByCohortCodeId(c.getId()));
            rows.add(r);
        }
        Map<String, Object> out = new HashMap<>();
        out.put("collegeCode", p.getCollegeCode());
        out.put("collegeName", p.getCollege());
        out.put("codes", rows);
        return ResponseEntity.ok(out);
    }

    /**
     * Placement: create a code. The first call also claims the college prefix
     * (collegeCode) and may correct the college name; the prefix is locked afterwards.
     */
    @PostMapping("/codes")
    public ResponseEntity<Map<String, Object>> create(@RequestBody Map<String, Object> body) {
        Optional<PlacementLogin> me = currentPlacement();
        if (me.isEmpty()) {
            return msg(HttpStatus.FORBIDDEN, "Only placement accounts can do this.");
        }
        PlacementLogin p = me.get();

        String program = String.valueOf(body.getOrDefault("program", "")).trim();
        String tag = CohortCodeService.normalize(String.valueOf(body.getOrDefault("tag", "")));
        if (!PROGRAMS.contains(program)) {
            return msg(HttpStatus.BAD_REQUEST, "Please choose a program.");
        }
        if (!THREE_LETTERS.matcher(tag).matches()) {
            return msg(HttpStatus.BAD_REQUEST, "Specialisation must be exactly 3 letters (A-Z).");
        }
        int year;
        try {
            year = Integer.parseInt(String.valueOf(body.get("batchYear")).trim());
        } catch (Exception e) {
            return msg(HttpStatus.BAD_REQUEST, "Please choose a batch year.");
        }
        if (year >= 0 && year <= 99) {
            year += 2000;
        }
        if (year < 2000 || year > 2099) {
            return msg(HttpStatus.BAD_REQUEST, "Please choose a valid batch year.");
        }

        // College name (optional correction) and prefix (first time only)
        Object nameObj = body.get("collegeName");
        if (nameObj != null && !String.valueOf(nameObj).isBlank()) {
            p.setCollege(String.valueOf(nameObj).trim());
        }
        String requestedPrefix = CohortCodeService.normalize(String.valueOf(body.getOrDefault("collegeCode", "")));
        if (p.getCollegeCode() == null || p.getCollegeCode().isBlank()) {
            if (!THREE_LETTERS.matcher(requestedPrefix).matches()) {
                return msg(HttpStatus.BAD_REQUEST, "College code must be exactly 3 letters (A-Z).");
            }
            if (placementRepository.existsByCollegeCodeAndIdNot(requestedPrefix, p.getId())) {
                return msg(HttpStatus.CONFLICT, "College code already taken, choose another.");
            }
            p.setCollegeCode(requestedPrefix);
        } else if (!requestedPrefix.isEmpty() && !requestedPrefix.equals(p.getCollegeCode())) {
            return msg(HttpStatus.BAD_REQUEST, "Your college code is already set and cannot be changed.");
        }

        String code = p.getCollegeCode() + "-" + tag + "-" + String.format("%02d", year % 100);
        if (cohortRepository.existsByCode(code)) {
            return msg(HttpStatus.CONFLICT, "You have already created " + code + ".");
        }

        try {
            placementRepository.save(p);
            CohortCode c = new CohortCode();
            c.setCode(code);
            c.setPlacementId(p.getId());
            c.setProgram(program);
            c.setTag(tag);
            c.setBatchYear(year);
            cohortRepository.save(c);
        } catch (DataIntegrityViolationException e) {
            return msg(HttpStatus.CONFLICT, "College code already taken, choose another.");
        }

        Map<String, Object> out = new HashMap<>();
        out.put("code", code);
        out.put("collegeCode", p.getCollegeCode());
        return ResponseEntity.status(HttpStatus.CREATED).body(out);
    }
}
