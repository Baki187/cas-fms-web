package com.casfms.domain;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * Tüm zaman damgalarının tek kaynağı. PostgreSQL TIMESTAMP mikrosaniye hassasiyetindedir ve fazlasını
 * yuvarlar; yuvarlama bir değeri ileri kaydırıp "updatedAt ≤ calculatedAt" karşılaştırmasını bozabilir.
 * Bu yüzden değerler baştan mikrosaniyeye kesilir: bellekteki değer ile veritabanındaki değer aynıdır.
 */
public final class Timestamps {

    private Timestamps() {
    }

    public static LocalDateTime now() {
        return LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);
    }
}
