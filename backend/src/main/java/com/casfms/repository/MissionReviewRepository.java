package com.casfms.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.casfms.domain.MissionReview;

public interface MissionReviewRepository extends JpaRepository<MissionReview, Long> {

    /** İnceleme geçmişi, yeniden eskiye (REQ-FLOW-03). */
    @EntityGraph(attributePaths = "pilot")
    List<MissionReview> findByMissionIdOrderByCreatedAtDescIdDesc(Long missionId);
}
