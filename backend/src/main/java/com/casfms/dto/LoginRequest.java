package com.casfms.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** Giriş isteği (REQ-AUTH-01). */
public record LoginRequest(
    @Schema(example = "100001")
    @NotBlank(message = ValidationRules.SERVICE_NUMBER_REQUIRED)
    @Pattern(regexp = ValidationRules.SERVICE_NUMBER_REGEX, message = ValidationRules.SERVICE_NUMBER_FORMAT)
    String serviceNumber,

    @NotBlank(message = "Parola zorunludur")
    String password
) {
}
