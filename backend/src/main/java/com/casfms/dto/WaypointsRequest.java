package com.casfms.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

/** Rota noktalarının tamamı; sıra listedeki sıradır. Sayı ve üs/hedef kuralları serviste kontrol edilir (422). */
public record WaypointsRequest(
    @NotNull(message = "Rota noktası listesi zorunludur")
    @Valid
    List<@NotNull(message = "Liste elemanı boş olamaz") WaypointRequest> points
) {
}
