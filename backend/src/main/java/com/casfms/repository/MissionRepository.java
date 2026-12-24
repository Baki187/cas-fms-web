package com.casfms.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.casfms.domain.Mission;
import com.casfms.domain.MissionStatus;

public interface MissionRepository extends JpaRepository<Mission, Long> {

    List<Mission> findByPilotId(Long pilotId);

    List<Mission> findByPlannerId(Long plannerId);

    List<Mission> findByPlannerServiceNumberOrderByCreatedAtDescIdDesc(String serviceNumber);

    /** Pilotun görev listesi: yalnızca verilen durumlardaki kendi görevleri (REQ-FLOW-02). */
    List<Mission> findByPilotServiceNumberAndStatusInOrderByCreatedAtDescIdDesc(String serviceNumber,
                                                                              Collection<MissionStatus> statuses);

    List<Mission> findByPlannerServiceNumberAndStatusOrderByCreatedAtDescIdDesc(String serviceNumber, MissionStatus status);

    long countByPilotServiceNumberAndStatus(String serviceNumber, MissionStatus status);

    /** Bir durumdaki görev sayısı. */
    record StatusCount(MissionStatus status, long count) {
    }

    /** Planlamacının görevleri duruma göre; hiç görev olmayan durum sonuçta yer almaz (REQ-DASH-02). */
    @Query("SELECT new com.casfms.repository.MissionRepository$StatusCount(m.status, COUNT(m)) FROM Mission m "
        + "WHERE m.planner.serviceNumber = :serviceNumber GROUP BY m.status")
    List<StatusCount> countByStatusForPlanner(@Param("serviceNumber") String serviceNumber);

    boolean existsByAircraftId(Long aircraftId);
}
