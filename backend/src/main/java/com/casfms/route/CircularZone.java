package com.casfms.route;

/** Rotanın girmemesi gereken dairesel bölge. */
public record CircularZone(GeoPoint center, double radiusNm) {
}
