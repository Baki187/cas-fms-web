package com.casfms.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** Ayar değeri. Biçim kuralı anahtara bağlıdır, serviste kontrol edilir (boş duyuru metni geçerlidir). */
public record SettingUpdateRequest(
    @Schema(example = "true")
    @NotNull(message = "Değer zorunludur")
    String value
) {
}
