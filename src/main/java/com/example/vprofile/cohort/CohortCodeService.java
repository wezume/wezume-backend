package com.example.vprofile.cohort;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.example.vprofile.logincredentials.User;

@Service
public class CohortCodeService {

    public static final String CLOSED_MESSAGE =
            "This code is no longer active. Please ask your placement cell for a new one.";

    @Autowired
    private CohortCodeRepository repository;

    // A code accepts new joins for this many days after creation (and while enabled = 1).
    @Value("${cohort.code.valid-days:90}")
    private long validDays;

    public static String normalize(String code) {
        return code == null ? "" : code.trim().toUpperCase();
    }

    public boolean isOpen(CohortCode c) {
        return c.isEnabled() && c.getCreatedAt().plusDays(validDays).isAfter(LocalDateTime.now());
    }

    public Optional<CohortCode> find(String code) {
        return repository.findByCode(normalize(code));
    }

    /**
     * Resolves a code a student wants to join. Re-entering the code the student is
     * already in is always accepted; new joins need an open code.
     * @throws IllegalArgumentException with a user-facing message
     */
    public CohortCode resolveForJoin(String code, User current) {
        CohortCode c = find(code).orElseThrow(() -> new IllegalArgumentException("Invalid college code."));
        boolean alreadyMember = current != null && c.getId().equals(current.getCohortCodeId());
        if (!alreadyMember && !isOpen(c)) {
            throw new IllegalArgumentException(CLOSED_MESSAGE);
        }
        return c;
    }

    /** Links the student to the code and syncs their Education to the code's program. */
    public void applyToUser(User user, CohortCode c) {
        user.setCohortCodeId(c.getId());
        user.setEducation(c.getProgram());
    }

    public List<CohortCode> codesOf(Long placementId) {
        return repository.findByPlacementIdOrderByIdDesc(placementId);
    }
}
