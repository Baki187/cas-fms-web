package com.casfms.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.casfms.domain.HardpointCompatibility;

public interface HardpointCompatibilityRepository extends JpaRepository<HardpointCompatibility, Long> {

    boolean existsByHardpointIdAndMunitionId(Long hardpointId, Long munitionId);
}
