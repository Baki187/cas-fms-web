package com.casfms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Giriş isteği (REQ-AUTH-01).
 * Pattern boş metni kabul eder ki boş sicil no için yalnızca "zorunludur" mesajı dönsün.
 */
public record LoginRequest(
    @NotBlank(message = "Sicil numarası zorunludur")
    @Pattern(regexp = "(\\d{6,10})?", message = "Sicil numarası 6–10 haneli rakamlardan oluşmalıdır")
    String serviceNumber,

    @NotBlank(message = "Parola zorunludur")
    String password
) {
}
