package com.casfms.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.casfms.domain.Waypoint;

public interface WaypointRepository extends JpaRepository<Waypoint, Long> {
}
