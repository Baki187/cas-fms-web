package com.casfms.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.casfms.domain.Hardpoint;

public interface HardpointRepository extends JpaRepository<Hardpoint, Long> {

    List<Hardpoint> findByAircraftTypeIdOrderByStationNo(Long aircraftTypeId);

    boolean existsByAircraftTypeIdAndStationNo(Long aircraftTypeId, int stationNo);

    boolean existsByAircraftTypeIdAndStationNoAndIdNot(Long aircraftTypeId, int stationNo, Long id);

    /** Hiç uyumlu yükü tanımlanmamış istasyon sayısı (REQ-DASH-02). */
    @Query("SELECT COUNT(h) FROM Hardpoint h WHERE NOT EXISTS "
        + "(SELECT c.id FROM HardpointCompatibility c WHERE c.hardpoint = h)")
    long countWithoutCompatibleMunition();
}
