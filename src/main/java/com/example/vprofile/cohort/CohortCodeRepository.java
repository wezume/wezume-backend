package com.example.vprofile.cohort;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CohortCodeRepository extends JpaRepository<CohortCode, Long> {
    Optional<CohortCode> findByCode(String code);

    boolean existsByCode(String code);

    List<CohortCode> findByPlacementIdOrderByIdDesc(Long placementId);
}
