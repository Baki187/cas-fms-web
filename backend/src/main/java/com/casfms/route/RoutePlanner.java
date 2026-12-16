package com.casfms.route;

import com.casfms.calc.GeoUtils;
import com.casfms.route.LocalProjection.PlanePoint;
import java.util.ArrayList;
import java.util.List;

/** REQ-ROUTE-01..04: rota noktaları arasında kısıtlı bölgelerden kaçınan yolu bulur. */
public class RoutePlanner {

    /**
     * @throws IllegalArgumentException 2'den az nokta, geçersiz koordinat veya pozitif olmayan yarıçap
     */
    public RouteResult plan(List<GeoPoint> waypoints, List<CircularZone> zones) {
        validate(waypoints, zones);

        if (waypoints.stream().anyMatch(point -> isInAnyZone(point, zones))) {
            return failed(RouteFailure.POINT_IN_ZONE);
        }

        List<RouteLeg> legs = new ArrayList<>();
        double totalLength = 0;
        for (int i = 1; i < waypoints.size(); i++) {
            RouteLeg leg = planLeg(waypoints.get(i - 1), waypoints.get(i), zones);
            if (leg == null) {
                return failed(RouteFailure.NO_PATH);
            }
            legs.add(leg);
            totalLength += leg.lengthNm();
        }
        return new RouteResult(true, List.copyOf(legs), totalLength, RouteFailure.NONE);
    }

    /** Yol yoksa {@code null}. */
    private RouteLeg planLeg(GeoPoint from, GeoPoint to, List<CircularZone> zones) {
        LocalProjection projection = new LocalProjection(from);
        List<PlaneZone> planeZones = zones.stream()
                .map(zone -> PlaneZone.of(zone, from, projection))
                .toList();

        List<PlanePoint> planePath =
                new GridPathFinder(projection.toPlane(from), projection.toPlane(to), planeZones).findPath();
        if (planePath.isEmpty()) {
            return null;
        }

        // Uçlar geri dönüşümden değil, gerçek noktalardan alınır.
        List<GeoPoint> path = new ArrayList<>();
        path.add(from);
        planePath.subList(1, planePath.size() - 1).forEach(point -> path.add(projection.toGeo(point)));
        path.add(to);

        double length = 0;
        for (int i = 1; i < path.size(); i++) {
            GeoPoint a = path.get(i - 1);
            GeoPoint b = path.get(i);
            length += GeoUtils.haversineNm(a.lat(), a.lon(), b.lat(), b.lon());
        }
        return new RouteLeg(from, to, List.copyOf(path), length);
    }

    private boolean isInAnyZone(GeoPoint point, List<CircularZone> zones) {
        LocalProjection projection = new LocalProjection(point);
        PlanePoint planePoint = projection.toPlane(point);
        return zones.stream()
                .anyMatch(zone -> PlaneZone.of(zone, point, projection).contains(planePoint));
    }

    private static RouteResult failed(RouteFailure failure) {
        return new RouteResult(false, List.of(), 0, failure);
    }

    private void validate(List<GeoPoint> waypoints, List<CircularZone> zones) {
        if (waypoints == null || waypoints.size() < 2) {
            throw new IllegalArgumentException("Rota için en az 2 nokta gereklidir");
        }
        if (zones == null) {
            throw new IllegalArgumentException("Bölge listesi boş olabilir ama null olamaz");
        }
        waypoints.forEach(RoutePlanner::validatePoint);
        for (CircularZone zone : zones) {
            validatePoint(zone.center());
            // "!(> 0)" NaN değerini de reddeder
            if (!(zone.radiusNm() > 0)) {
                throw new IllegalArgumentException("Bölge yarıçapı sıfırdan büyük olmalıdır");
            }
        }
    }

    private static void validatePoint(GeoPoint point) {
        if (point == null || !(Math.abs(point.lat()) <= 90) || !(Math.abs(point.lon()) <= 180)) {
            throw new IllegalArgumentException("Geçersiz koordinat: enlem -90..90, boylam -180..180 olmalıdır");
        }
    }
}
