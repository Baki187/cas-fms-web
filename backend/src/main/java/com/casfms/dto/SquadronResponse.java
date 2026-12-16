package com.casfms.dto;

import com.casfms.domain.Squadron;

public record SquadronResponse(Long id, String name, Long airBaseId, String airBaseName) {

    public static SquadronResponse from(Squadron s) {
        return new SquadronResponse(s.getId(), s.getName(), s.getAirBase().getId(), s.getAirBase().getName());
    }
}
