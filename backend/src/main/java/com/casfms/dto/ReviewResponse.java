package com.casfms.dto;

import java.time.LocalDateTime;

import com.casfms.domain.MissionReview;
import com.casfms.domain.ReviewDecision;

/** İnceleme geçmişi satırı (REQ-FLOW-03). Pilot sicil no ile verilmez. */
public record ReviewResponse(
    Long id,
    ReviewDecision decision,
    String note,
    String pilotRank,
    String pilotName,
    LocalDateTime createdAt
) {

    public static ReviewResponse from(MissionReview r) {
        return new ReviewResponse(r.getId(), r.getDecision(), r.getNote(),
            r.getPilot().getRank(), r.getPilot().getFullName(), r.getCreatedAt());
    }
}
