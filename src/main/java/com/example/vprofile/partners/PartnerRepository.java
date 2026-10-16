package com.example.vprofile.partners;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PartnerRepository extends JpaRepository<Partner, Long> {
    List<Partner> findAllByTypeOrderByIdAsc(PartnerType type);
}
