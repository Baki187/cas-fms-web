package com.casfms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Parola değiştirme (REQ-USER-06). Alanların birbirine bağlı kuralları ProfileService'tedir. */
public record PasswordChangeRequest(
    @NotBlank(message = "Mevcut parola zorunludur")
    String currentPassword,

    // Boş metin de "en az 8 karakter" mesajını alsın diye @NotBlank değil
    @NotNull(message = "Yeni parola zorunludur")
    @Size(min = 8, message = "Parola en az 8 karakter olmalıdır")
    String newPassword,

    @NotBlank(message = "Yeni parola tekrarı zorunludur")
    String newPasswordConfirm
) {
}
