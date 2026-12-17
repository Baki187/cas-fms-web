package com.casfms.dto;

import java.util.List;

/**
 * Önizleme sonucu. Kural ihlalleri hata değildir: {@code warnings} listesinde döner (arayüz anlık uyarı gösterir).
 */
public record LoadoutPreviewResponse(
    double totalDragIndex,
    double grossWeightLb,
    double fuelFlowLbPerHr,
    List<String> warnings
) {
}
