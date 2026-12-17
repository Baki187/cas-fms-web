package com.casfms.service;

import java.util.ArrayList;
import java.util.List;

import com.casfms.domain.Hardpoint;
import com.casfms.domain.Munition;

/**
 * Tek bir istasyon–mühimmat eşleşmesinin kuralları (REQ-MSN-03). Saf Java: yükleme kaydı da önizleme de
 * aynı kuralı kullanır. Dönen mesajlar istasyon numarasını içerir.
 */
final class LoadoutRules {

    private LoadoutRules() {
    }

    /**
     * @param aircraftTypeId görevin (ya da önizlemenin) uçak tipi kimliği
     * @param compatible     mühimmat bu istasyona takılabiliyor mu (hardpoint_compatibility)
     * @return ihlal mesajları; boşsa eşleşme geçerlidir
     */
    static List<String> stationViolations(Hardpoint hardpoint, Munition munition, long aircraftTypeId,
                                          boolean compatible) {
        String station = "İstasyon " + hardpoint.getStationNo() + ": ";
        List<String> violations = new ArrayList<>();
        if (hardpoint.getAircraftType().getId() != aircraftTypeId) {
            violations.add(station + "bu uçak tipine ait değil");
        }
        if (!compatible) {
            violations.add(station + "uyumsuz yük");
        }
        // Kaydın ağırlığı istasyon azami yüküne eşit olabilir (sınır değer geçerlidir)
        if (munition.getWeightLb() > hardpoint.getMaxLoadLb()) {
            violations.add(station + "azami yük aşıldı");
        }
        return violations;
    }
}
