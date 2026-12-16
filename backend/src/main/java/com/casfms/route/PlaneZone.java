package com.casfms.route;

import com.casfms.route.LocalProjection.PlanePoint;

/**
 * Bir bacağın düzlemine taşınmış bölge. {@code limit}: yarıçap + güvenlik payı.
 *
 * <p>Uzaklıklar, bölge merkezinin enlemine göre ölçülür ({@code xScale}); böylece bacak
 * başlangıcından kuzeye/güneye uzaklaştıkça izdüşüm hatası güvenlik payını yemez.
 */
record PlaneZone(PlanePoint center, double xScale, double limit) {

    static PlaneZone of(CircularZone zone, GeoPoint origin, LocalProjection projection) {
        double xScale = Math.cos(Math.toRadians(zone.center().lat()))
                / Math.cos(Math.toRadians(origin.lat()));
        return new PlaneZone(projection.toPlane(zone.center()), xScale,
                zone.radiusNm() + RouteConstants.SAFETY_MARGIN_NM);
    }

    /** Nokta bölgenin (yarıçap + güvenlik payı) içinde veya sınırında mı. */
    boolean contains(PlanePoint p) {
        double dx = (p.x() - center.x()) * xScale;
        double dy = p.y() - center.y();
        return dx * dx + dy * dy <= limit * limit;
    }

    /** a–b doğru parçası daireyi kesiyor veya ona değiyor mu. */
    boolean intersects(PlanePoint a, PlanePoint b) {
        double ax = (a.x() - center.x()) * xScale;
        double ay = a.y() - center.y();
        double dx = (b.x() - a.x()) * xScale;
        double dy = b.y() - a.y();
        double lengthSquared = dx * dx + dy * dy;
        // Parça üzerinde daire merkezine en yakın noktanın parametresi (0..1)
        double t = lengthSquared == 0 ? 0 : Math.clamp(-(ax * dx + ay * dy) / lengthSquared, 0.0, 1.0);
        double nx = ax + t * dx;
        double ny = ay + t * dy;
        return nx * nx + ny * ny <= limit * limit;
    }
}
