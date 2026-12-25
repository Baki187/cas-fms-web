package com.casfms.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.casfms.domain.AirBase;

public interface AirBaseRepository extends JpaRepository<AirBase, Long> {

    /** Varsayılan üs: ilk kayıt (başlangıç verisinde LTAT). */
    Optional<AirBase> findFirstByOrderByIdAsc();

    boolean existsByIcaoCode(String icaoCode);

    boolean existsByIcaoCodeAndIdNot(String icaoCode, Long id);
}
