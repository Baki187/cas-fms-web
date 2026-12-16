package com.casfms.dto;

import com.casfms.domain.User;

/** Görev atamasında seçilebilecek pilot; sicil no bilerek verilmez. */
public record PilotResponse(Long id, String rank, String fullName) {

    public static PilotResponse from(User user) {
        return new PilotResponse(user.getId(), user.getRank(), user.getFullName());
    }
}
