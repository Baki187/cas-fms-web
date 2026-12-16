package com.casfms.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.casfms.domain.AirBase;

public interface AirBaseRepository extends JpaRepository<AirBase, Long> {

    boolean existsByIcaoCode(String icaoCode);

    boolean existsByIcaoCodeAndIdNot(String icaoCode, Long id);
}
