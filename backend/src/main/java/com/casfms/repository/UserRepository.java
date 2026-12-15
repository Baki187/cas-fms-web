package com.casfms.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.casfms.domain.User;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByServiceNumber(String serviceNumber);
}
