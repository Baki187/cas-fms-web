package com.casfms.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.casfms.domain.MissionReview;
import com.casfms.domain.ReviewDecision;

public interface MissionReviewRepository extends JpaRepository<MissionReview, Long> {

    /** İnceleme geçmişi, yeniden eskiye (REQ-FLOW-03). */
    @EntityGraph(attributePaths = "pilot")
    List<MissionReview> findByMissionIdOrderByCreatedAtDescIdDesc(Long missionId);

    /** Görevin verilen türdeki son kararı (ör. son revizyon notu). */
    Optional<MissionReview> findFirstByMissionIdAndDecisionOrderByCreatedAtDescIdDesc(Long missionId,
                                                                                     ReviewDecision decision);

    /** Pilotun verilen türdeki son kararı (ör. son onayladığı görev). */
    @EntityGraph(attributePaths = "mission")
    Optional<MissionReview> findFirstByPilotServiceNumberAndDecisionOrderByCreatedAtDescIdDesc(String serviceNumber,
                                                                                              ReviewDecision decision);
}
