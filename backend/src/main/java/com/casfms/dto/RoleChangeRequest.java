package com.casfms.dto;

import com.casfms.domain.Role;

import jakarta.validation.constraints.NotNull;

/** Rol değişikliği (REQ-USER-02). */
public record RoleChangeRequest(@NotNull(message = "Rol zorunludur") Role role) {
}
