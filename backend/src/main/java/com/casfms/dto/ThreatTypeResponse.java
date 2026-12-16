package com.casfms.dto;

import com.casfms.domain.ThreatType;

public record ThreatTypeResponse(Long id, String name, double engagementRadiusNm) {

    public static ThreatTypeResponse from(ThreatType t) {
        return new ThreatTypeResponse(t.getId(), t.getName(), t.getEngagementRadiusNm());
    }
}
