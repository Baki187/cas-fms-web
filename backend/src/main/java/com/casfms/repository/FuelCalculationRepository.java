package com.casfms.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.casfms.domain.FuelCalculation;

public interface FuelCalculationRepository extends JpaRepository<FuelCalculation, Long> {

    /** Hesap geçmişi, yeniden eskiye (REQ-CALC-12). */
    @EntityGraph(attributePaths = "weatherSnapshot")
    List<FuelCalculation> findByMissionIdOrderByCalculatedAtDescIdDesc(Long missionId);

    @EntityGraph(attributePaths = "weatherSnapshot")
    Optional<FuelCalculation> findFirstByMissionIdOrderByCalculatedAtDescIdDesc(Long missionId);
}
