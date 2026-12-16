package com.casfms.dto;

import com.casfms.domain.Role;
import com.casfms.domain.User;

/** Yönetici ekranındaki kullanıcı bilgisi. Parola hash'i bilerek yoktur. */
public record AdminUserResponse(Long id, String serviceNumber, String fullName, String rank, Role role,
                                boolean active) {

    public static AdminUserResponse from(User user) {
        return new AdminUserResponse(user.getId(), user.getServiceNumber(), user.getFullName(), user.getRank(),
            user.getRole(), user.isActive());
    }
}
