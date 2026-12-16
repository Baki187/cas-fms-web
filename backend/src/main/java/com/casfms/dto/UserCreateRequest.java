package com.casfms.dto;

import com.casfms.domain.Role;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Yeni kullanıcı (REQ-USER-01). */
public record UserCreateRequest(
    @Schema(example = "400001")
    @NotBlank(message = ValidationRules.SERVICE_NUMBER_REQUIRED)
    @Pattern(regexp = ValidationRules.SERVICE_NUMBER_REGEX, message = ValidationRules.SERVICE_NUMBER_FORMAT)
    String serviceNumber,

    @NotBlank(message = "Ad soyad zorunludur")
    @Size(max = 100, message = "Ad soyad en fazla 100 karakter olabilir")
    String fullName,

    @NotBlank(message = "Rütbe zorunludur")
    @Size(max = 30, message = "Rütbe en fazla 30 karakter olabilir")
    String rank,

    @NotNull(message = "Rol zorunludur")
    Role role,

    // 72: BCrypt'in işleyebildiği üst sınır (bayt cinsinden kontrol serviste)
    @NotBlank(message = "Parola zorunludur")
    @Size(min = 8, max = 72, message = "Parola 8–72 karakter olmalıdır")
    String password
) {
}
