package com.casfms.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.casfms.domain.HardpointCompatibility;

public interface HardpointCompatibilityRepository extends JpaRepository<HardpointCompatibility, Long> {

    boolean existsByHardpointIdAndMunitionId(Long hardpointId, Long munitionId);

    @EntityGraph(attributePaths = "munition")
    List<HardpointCompatibility> findByHardpointId(Long hardpointId);

    @EntityGraph(attributePaths = {"hardpoint", "munition"})
    List<HardpointCompatibility> findByHardpointAircraftTypeId(Long aircraftTypeId);

    void deleteByMunitionId(Long munitionId);

    void deleteByHardpointId(Long hardpointId);
}
