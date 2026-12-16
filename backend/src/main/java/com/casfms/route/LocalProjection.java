package com.casfms.route;

import com.casfms.calc.CalcConstants;

/**
 * Bir referans noktasına göre lat/lon ↔ x/y (NM) dönüşümü (equirectangular):
 * {@code x = R·Δlon·cos(lat0)}, {@code y = R·Δlat}.
 *
 * <p>Dünyayı referans noktasının çevresinde düz kabul eder; birkaç yüz NM'lik alanlar
 * için yeterlidir. Kutuplar ve ±180 boylam geçişi desteklenmez.
 */
public class LocalProjection {

    /** Düzlemdeki nokta: x doğuya, y kuzeye, NM. */
    public record PlanePoint(double x, double y) {
    }

    private final GeoPoint origin;
    private final double cosLat0;

    public LocalProjection(GeoPoint origin) {
        this.origin = origin;
        this.cosLat0 = Math.cos(Math.toRadians(origin.lat()));
    }

    public PlanePoint toPlane(GeoPoint point) {
        double x = CalcConstants.EARTH_RADIUS_NM * Math.toRadians(point.lon() - origin.lon()) * cosLat0;
        double y = CalcConstants.EARTH_RADIUS_NM * Math.toRadians(point.lat() - origin.lat());
        return new PlanePoint(x, y);
    }

    public GeoPoint toGeo(PlanePoint point) {
        double lat = origin.lat() + Math.toDegrees(point.y() / CalcConstants.EARTH_RADIUS_NM);
        double lon = origin.lon() + Math.toDegrees(point.x() / (CalcConstants.EARTH_RADIUS_NM * cosLat0));
        return new GeoPoint(lat, lon);
    }
}
