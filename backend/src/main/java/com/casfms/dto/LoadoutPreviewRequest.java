package com.casfms.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

/** Canlı gösterge önizlemesi (REQ-MSN-04). Hiçbir şey kaydetmez. */
@UniqueHardpoints
public record LoadoutPreviewRequest(
    @NotNull(message = "Uçak tipi zorunludur")
    Long aircraftTypeId,

    @NotNull(message = "Yükleme listesi zorunludur")
    @Valid
    List<@NotNull(message = "Liste elemanı boş olamaz") LoadoutItemRequest> items
) implements HasLoadoutItems {
}
