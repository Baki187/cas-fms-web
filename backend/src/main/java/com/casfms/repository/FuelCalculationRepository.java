package com.casfms.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.casfms.domain.FuelCalculation;

public interface FuelCalculationRepository extends JpaRepository<FuelCalculation, Long> {
}
