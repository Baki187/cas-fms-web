package com.casfms.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.casfms.domain.WeatherSnapshot;

public interface WeatherSnapshotRepository extends JpaRepository<WeatherSnapshot, Long> {
}
