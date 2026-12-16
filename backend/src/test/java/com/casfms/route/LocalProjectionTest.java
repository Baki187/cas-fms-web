package com.casfms.route;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

class LocalProjectionTest {

    // Özellik: düzleme gidip geri dönmek noktayı değiştirmez.
    @Test
    @Tag("REQ-ROUTE-01")
    @DisplayName("REQ-ROUTE-01: lat/lon → x/y → lat/lon gidiş-dönüş")
    void roundTripReturnsSamePoint() {
        LocalProjection projection = new LocalProjection(new GeoPoint(38.4353, 38.0909));
        GeoPoint point = new GeoPoint(37.8940, 40.2010);

        GeoPoint back = projection.toGeo(projection.toPlane(point));

        assertEquals(point.lat(), back.lat(), 1e-6);
        assertEquals(point.lon(), back.lon(), 1e-6);
    }
}
