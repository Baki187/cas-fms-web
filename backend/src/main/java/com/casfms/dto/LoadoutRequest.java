package com.casfms.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

/** Yükleme listesinin tamamı; gönderilen liste mevcut yüklemenin yerine geçer (REQ-MSN-03). */
@UniqueHardpoints
public record LoadoutRequest(
    @NotNull(message = "Yükleme listesi zorunludur")
    @Valid
    List<@NotNull(message = "Liste elemanı boş olamaz") LoadoutItemRequest> items
) implements HasLoadoutItems {
}
