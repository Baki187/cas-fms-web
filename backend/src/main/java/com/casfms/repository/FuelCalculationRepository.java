package com.casfms.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.casfms.domain.FuelCalculation;

public interface FuelCalculationRepository extends JpaRepository<FuelCalculation, Long> {

    /** Hesap geçmişi, yeniden eskiye (REQ-CALC-12). */
    @EntityGraph(attributePaths = "weatherSnapshot")
    List<FuelCalculation> findByMissionIdOrderByCalculatedAtDescIdDesc(Long missionId);

    @EntityGraph(attributePaths = "weatherSnapshot")
    Optional<FuelCalculation> findFirstByMissionIdOrderByCalculatedAtDescIdDesc(Long missionId);

    /** Planlamacının tüm görevlerindeki son 5 hesap (REQ-DASH-02). */
    @EntityGraph(attributePaths = "mission")
    List<FuelCalculation> findTop5ByMissionPlannerServiceNumberOrderByCalculatedAtDescIdDesc(String serviceNumber);

    /** Planlamacının tüm görevlerindeki hesaplardan bir sayfa (REQ-CALC-14). feasible null ise hepsi; start dahil, end hariç. */
    @EntityGraph(attributePaths = {"mission", "weatherSnapshot"})
    @Query("SELECT c FROM FuelCalculation c WHERE c.mission.planner.serviceNumber = :serviceNumber "
        + "AND (:feasible IS NULL OR c.feasible = :feasible) "
        + "AND c.calculatedAt >= :start AND c.calculatedAt < :end")
    Page<FuelCalculation> findPlannerHistory(@Param("serviceNumber") String serviceNumber,
                                             @Param("feasible") Boolean feasible,
                                             @Param("start") LocalDateTime start,
                                             @Param("end") LocalDateTime end,
                                             Pageable pageable);
}
