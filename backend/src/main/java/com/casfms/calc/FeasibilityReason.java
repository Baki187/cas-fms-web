package com.casfms.calc;

/** REQ-CALC-11: "UYGUN DEĞİL" gerekçeleri. */
public enum FeasibilityReason {
    FUEL_INSUFFICIENT("Gerekli yakıt iç yakıt kapasitesini aşıyor"),
    OVERWEIGHT("Brüt ağırlık azami kalkış ağırlığını aşıyor"),
    STATION_OVERLOAD("İstasyon azami yükü aşıldı"),
    STATION_INCOMPATIBLE("İstasyona uyumsuz yük"),
    ROUTE_NOT_FOUND("Kısıtlı bölgelerden kaçınan rota bulunamadı"),
    WIND_LIMIT("Yer hızı sıfır veya altında, rüzgâr limiti aşıldı");

    private final String message;

    FeasibilityReason(String message) {
        this.message = message;
    }

    public String getMessage() {
        return message;
    }
}
