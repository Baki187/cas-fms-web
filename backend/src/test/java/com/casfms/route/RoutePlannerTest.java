package com.casfms.route;

import static com.casfms.route.RouteConstants.CELL_SIZE_NM;
import static com.casfms.route.RouteConstants.SAFETY_MARGIN_NM;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.casfms.calc.GeoUtils;
import com.casfms.route.LocalProjection.PlanePoint;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

class RoutePlannerTest {

    private static final GeoPoint A = new GeoPoint(38.4353, 38.0909);
    private static final GeoPoint B = new GeoPoint(37.8940, 40.2010);
    private static final GeoPoint MIDPOINT =
            new GeoPoint((A.lat() + B.lat()) / 2, (A.lon() + B.lon()) / 2);

    private final RoutePlanner planner = new RoutePlanner();

    // Özellik: bölge yokken rota düz çizgiye eşittir.
    @Test
    @Tag("REQ-ROUTE-03")
    @DisplayName("REQ-ROUTE-03: Bölge yoksa rota uzunluğu düz mesafeye eşit")
    void withoutZonesRouteIsStraight() {
        RouteResult result = planner.plan(List.of(A, B), List.of());

        assertTrue(result.found());
        assertEquals(RouteFailure.NONE, result.failure());
        double straight = distance(A, B);
        assertEquals(straight, result.totalLengthNm(), straight * 0.05); // gereksinim sınırı
        assertEquals(straight, result.totalLengthNm(), straight * 0.01); // düzeltme sayesinde
    }

    // Özellikler: rota bulunur, bölgeye hiç girmez, düz çizgiden uzundur ama yarım daireden fazla dolanmaz.
    @Test
    @Tag("REQ-ROUTE-01")
    @DisplayName("REQ-ROUTE-01: Düz çizginin üzerindeki bölgenin etrafından dolaşılır")
    void zoneOnTheLineIsAvoided() {
        CircularZone zone = new CircularZone(MIDPOINT, 13);

        RouteResult result = planner.plan(List.of(A, B), List.of(zone));

        assertTrue(result.found());
        List<GeoPoint> path = result.legs().get(0).path();
        assertPathAvoids(path, zone);
        double straight = distance(A, B);
        assertTrue(result.totalLengthNm() > straight);
        assertTrue(result.totalLengthNm()
                <= straight + Math.PI * (13 + SAFETY_MARGIN_NM) + 2 * CELL_SIZE_NM);
        assertEquals(A, path.get(0));
        assertEquals(B, path.get(path.size() - 1));
    }

    // Özellik: başlangıçtan kuzeye uzaklaşan bacakta da gerçek (haversine) uzaklık yarıçapın altına inmez.
    @Test
    @Tag("REQ-ROUTE-01")
    @DisplayName("REQ-ROUTE-01: Kuzeye uzun bacakta bölgeye gerçek uzaklık korunur")
    void longNorthboundLegKeepsRealDistance() {
        GeoPoint south = new GeoPoint(36.0, 38.0);
        GeoPoint north = new GeoPoint(42.0, 40.0);
        CircularZone zone = new CircularZone(new GeoPoint(41.0, 39.6667), 40);

        RouteResult result = planner.plan(List.of(south, north), List.of(zone));

        assertTrue(result.found());
        for (GeoPoint point : result.legs().get(0).path()) {
            assertTrue(distance(point, zone.center()) > zone.radiusNm(), () -> "Bölge içinde: " + point);
        }
    }

    // Özellik: başlangıç güvenlik payının hemen dışında ve bölge yolun üzerindeyken de rota bulunur.
    @Test
    @Tag("REQ-ROUTE-01")
    @DisplayName("REQ-ROUTE-01: Bölge sınırının hemen dışından başlayan rota bulunur")
    void startJustOutsideTheMarginIsRoutable() {
        CircularZone zone = new CircularZone(eastOf(A, 12.1), 10);

        RouteResult result = planner.plan(List.of(A, B), List.of(zone));

        assertTrue(result.found());
        assertPathAvoids(result.legs().get(0).path(), zone);
    }

    // Özellik: yoldan uzaktaki bölge rotayı uzatmaz.
    @Test
    @Tag("REQ-ROUTE-03")
    @DisplayName("REQ-ROUTE-03: Uzaktaki bölge rotayı etkilemez")
    void distantZoneDoesNotChangeRoute() {
        LocalProjection projection = new LocalProjection(A);
        PlanePoint end = projection.toPlane(B);
        double length = Math.hypot(end.x(), end.y());
        // Orta noktadan A–B'ye dik yönde 60 NM
        PlanePoint center = new PlanePoint(
                end.x() / 2 - end.y() / length * 60,
                end.y() / 2 + end.x() / length * 60);

        RouteResult result = planner.plan(List.of(A, B), List.of(new CircularZone(projection.toGeo(center), 6)));

        double straight = distance(A, B);
        assertEquals(straight, result.totalLengthNm(), straight * 0.01);
    }

    // Özellik: bölge içindeki başlangıç noktası rotayı geçersiz kılar.
    @Test
    @Tag("REQ-ROUTE-02")
    @DisplayName("REQ-ROUTE-02: Başlangıç noktası bölge içindeyse POINT_IN_ZONE")
    void startInsideZoneFails() {
        CircularZone zone = new CircularZone(eastOf(A, 5), 10);

        assertFailure(RouteFailure.POINT_IN_ZONE, planner.plan(List.of(A, B), List.of(zone)));
    }

    // Özellik: güvenlik payı bandı (yarıçap < uzaklık ≤ yarıçap + 2) da bölge sayılır.
    @Test
    @Tag("REQ-ROUTE-02")
    @DisplayName("REQ-ROUTE-02: Bitiş noktası güvenlik payı bandındaysa POINT_IN_ZONE")
    void goalInSafetyBandFails() {
        // uzaklık 11: yarıçap 10 < 11 ≤ 12
        CircularZone zone = new CircularZone(eastOf(B, 11), 10);

        assertFailure(RouteFailure.POINT_IN_ZONE, planner.plan(List.of(A, B), List.of(zone)));
    }

    // Özellik: hedef kapalı bir bölge halkasıyla çevriliyse yol yoktur.
    @Test
    @Tag("REQ-ROUTE-01")
    @DisplayName("REQ-ROUTE-01: Halka ile çevrili hedefe NO_PATH")
    void enclosedGoalHasNoPath() {
        // Komşu merkezler arası = 2 × 15 × sin(22,5°) = 11,48 NM < 10 + 10 → daireler örtüşür, halka kapalı.
        // B'nin her merkeze uzaklığı 15 NM > 10 + 2 → B hiçbir bölgenin içinde değil.
        LocalProjection projection = new LocalProjection(B);
        List<CircularZone> ring = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            double angle = Math.toRadians(45.0 * i);
            PlanePoint center = new PlanePoint(15 * Math.cos(angle), 15 * Math.sin(angle));
            ring.add(new CircularZone(projection.toGeo(center), 10));
        }

        assertFailure(RouteFailure.NO_PATH, planner.plan(List.of(A, B), ring));
    }

    // Özellik: n nokta n-1 bacak üretir ve toplam uzunluk bacakların toplamıdır.
    @Test
    @Tag("REQ-ROUTE-04")
    @DisplayName("REQ-ROUTE-04: Çok bacaklı rotada toplam uzunluk bacakların toplamı")
    void multiLegRoute() {
        GeoPoint c = new GeoPoint(38.7, 39.5);

        RouteResult result = planner.plan(List.of(A, B, c), List.of(new CircularZone(MIDPOINT, 13)));

        assertTrue(result.found());
        assertEquals(2, result.legs().size());
        RouteLeg first = result.legs().get(0);
        RouteLeg second = result.legs().get(1);
        assertEquals(A, first.from());
        assertEquals(B, first.to());
        assertEquals(B, second.from());
        assertEquals(c, second.to());
        assertEquals(first.lengthNm() + second.lengthNm(), result.totalLengthNm(), 1e-9);
    }

    // Özellik: aynı girdi her çalıştırmada aynı yolu verir.
    @Test
    @Tag("REQ-ROUTE-01")
    @DisplayName("REQ-ROUTE-01: Aynı girdi aynı yolu üretir")
    void sameInputGivesSamePath() {
        List<CircularZone> zones = List.of(new CircularZone(MIDPOINT, 13));

        RouteResult first = planner.plan(List.of(A, B), zones);
        RouteResult second = new RoutePlanner().plan(List.of(A, B), zones);

        assertEquals(first.legs().get(0).path(), second.legs().get(0).path());
    }

    // Özellik: geçersiz girdiler reddedilir.
    @Test
    @Tag("REQ-ROUTE-01")
    @DisplayName("REQ-ROUTE-01: 2'den az nokta, pozitif olmayan yarıçap ve geçersiz koordinat reddedilir")
    void invalidInputIsRejected() {
        assertRejected(List.of(A), List.of());
        assertRejected(List.of(A, B), List.of(new CircularZone(MIDPOINT, 0)));
        assertRejected(List.of(A, new GeoPoint(90.1, 40)), List.of());
        assertRejected(List.of(A, new GeoPoint(38, -180.1)), List.of());
        assertRejected(List.of(A, B), List.of(new CircularZone(new GeoPoint(Double.NaN, 40), 5)));
    }

    private void assertRejected(List<GeoPoint> waypoints, List<CircularZone> zones) {
        assertThrows(IllegalArgumentException.class, () -> planner.plan(waypoints, zones));
    }

    private static void assertFailure(RouteFailure expected, RouteResult result) {
        assertFalse(result.found());
        assertEquals(expected, result.failure());
        assertTrue(result.legs().isEmpty());
    }

    /**
     * Hiçbir nokta ve hiçbir parça (yarıçap + güvenlik payı) dairesine girmez.
     * Ölçüm, bölge merkezli düzlem izdüşümünde yapılır (merkez = (0,0)).
     */
    private static void assertPathAvoids(List<GeoPoint> path, CircularZone zone) {
        LocalProjection projection = new LocalProjection(zone.center());
        double limit = zone.radiusNm() + SAFETY_MARGIN_NM;
        for (GeoPoint point : path) {
            PlanePoint p = projection.toPlane(point);
            assertTrue(Math.hypot(p.x(), p.y()) > limit, () -> "Nokta bölge içinde: " + point);
        }
        for (int i = 1; i < path.size(); i++) {
            PlanePoint a = projection.toPlane(path.get(i - 1));
            PlanePoint b = projection.toPlane(path.get(i));
            double dx = b.x() - a.x();
            double dy = b.y() - a.y();
            double t = Math.clamp(-(a.x() * dx + a.y() * dy) / (dx * dx + dy * dy), 0.0, 1.0);
            double closest = Math.hypot(a.x() + t * dx, a.y() + t * dy);
            assertTrue(closest > limit, "Parça daireyi kesiyor, en yakın uzaklık: " + closest);
        }
    }

    private static GeoPoint eastOf(GeoPoint point, double nm) {
        return new LocalProjection(point).toGeo(new PlanePoint(nm, 0));
    }

    private static double distance(GeoPoint a, GeoPoint b) {
        return GeoUtils.haversineNm(a.lat(), a.lon(), b.lat(), b.lon());
    }
}
