package com.casfms.calc;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("REQ-CALC-04")
class GeoUtilsTest {

    // 1 derece yay = 3440,065 × π / 180 = 60,0405 NM
    private static final double ONE_DEGREE_NM = 60.0405;

    @Test
    @DisplayName("REQ-CALC-04: Ekvatorda 1 derece boylam farkı 60,0405 NM")
    void oneDegreeOfLongitudeOnEquator() {
        assertEquals(ONE_DEGREE_NM, GeoUtils.haversineNm(0, 0, 0, 1), 0.001);
    }

    @Test
    @DisplayName("REQ-CALC-04: 1 derece enlem farkı 60,0405 NM")
    void oneDegreeOfLatitude() {
        assertEquals(ONE_DEGREE_NM, GeoUtils.haversineNm(0, 0, 1, 0), 0.001);
    }

    @Test
    @DisplayName("REQ-CALC-04: Aynı noktanın mesafesi 0")
    void samePointIsZero() {
        assertEquals(0, GeoUtils.haversineNm(38.4353, 38.0909, 38.4353, 38.0909), 0.001);
    }

    @Test
    @DisplayName("REQ-CALC-04: Mesafe simetriktir (A→B = B→A)")
    void distanceIsSymmetric() {
        double forward = GeoUtils.haversineNm(38.4353, 38.0909, 37.8940, 40.2010);
        double backward = GeoUtils.haversineNm(37.8940, 40.2010, 38.4353, 38.0909);

        assertEquals(forward, backward, 0.001);
    }

    @Test
    @DisplayName("REQ-CALC-04: İki nokta arası bilinen mesafe 104,77 NM")
    void knownDistance() {
        assertEquals(104.77, GeoUtils.haversineNm(38.4353, 38.0909, 37.8940, 40.2010), 0.1);
    }
}
