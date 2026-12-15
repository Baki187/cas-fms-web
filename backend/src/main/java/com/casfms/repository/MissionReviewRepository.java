package com.casfms.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.casfms.domain.MissionReview;

public interface MissionReviewRepository extends JpaRepository<MissionReview, Long> {
}
