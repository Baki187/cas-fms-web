package com.casfms.calc;

/** Coğrafi hesaplar. */
public final class GeoUtils {

    private GeoUtils() {
    }

    /** REQ-CALC-04: iki koordinat (derece) arasındaki haversine mesafesi, NM. */
    public static double haversineNm(double lat1, double lon1, double lat2, double lon2) {
        double sinLat = Math.sin(Math.toRadians(lat2 - lat1) / 2);
        double sinLon = Math.sin(Math.toRadians(lon2 - lon1) / 2);
        double a = sinLat * sinLat
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * sinLon * sinLon;
        return 2 * CalcConstants.EARTH_RADIUS_NM * Math.asin(Math.sqrt(a));
    }
}
