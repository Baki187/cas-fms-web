package com.casfms.dto;

import com.casfms.domain.Role;
import com.casfms.domain.User;

/** Oturumdaki kullanıcının dışarı verilen bilgileri (entity dışarı verilmez). */
public record UserResponse(Long id, String serviceNumber, String fullName, String rank, Role role) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getServiceNumber(), user.getFullName(), user.getRank(), user.getRole());
    }
}
