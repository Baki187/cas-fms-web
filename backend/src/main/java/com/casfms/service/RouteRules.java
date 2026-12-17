package com.casfms.service;

import java.util.List;
import java.util.Optional;

import com.casfms.domain.WaypointType;

/**
 * REQ-MSN-05 rota kuralları: en az 2 nokta, ilk ve son nokta BASE, en az bir TARGET.
 * Saf Java; rota kaydı (MissionMapService) ve hesap ön koşulu (CalculationService) aynı kuralı kullanır.
 */
final class RouteRules {

    private RouteRules() {
    }

    /** @return ilk ihlalin Türkçe mesajı; rota geçerliyse boş */
    static Optional<String> violation(List<WaypointType> types) {
        if (types.size() < 2) {
            return Optional.of("Rota en az 2 noktadan oluşmalıdır");
        }
        if (types.get(0) != WaypointType.BASE) {
            return Optional.of("İlk rota noktası üs (BASE) olmalıdır");
        }
        if (types.get(types.size() - 1) != WaypointType.BASE) {
            return Optional.of("Son rota noktası üs (BASE) olmalıdır");
        }
        if (!types.contains(WaypointType.TARGET)) {
            return Optional.of("Rotada en az bir hedef (TARGET) noktası bulunmalıdır");
        }
        return Optional.empty();
    }
}
