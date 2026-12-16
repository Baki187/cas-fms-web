package com.casfms.route;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeout;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.casfms.calc.AircraftPerformance;
import com.casfms.calc.CalculationInput;
import com.casfms.calc.Leg;
import com.casfms.calc.LegPhase;
import com.casfms.calc.MissionCalculator;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

class RoutePerformanceTest {

    // Yaklaşık 300 × 300 NM alan (36..41 K, 35..41,3 D). 15 nokta güney (36,2) ve kuzey (40,8)
    // kenarları arasında zikzak çizer; 14 bacağın her biri iki bölge sırasının arasından geçer.
    // Noktaların bölge sıralarına uzaklığı yaklaşık 69 NM > 19 + 2 → hiçbiri bölge içinde değil.
    private static List<GeoPoint> waypoints() {
        List<GeoPoint> points = new ArrayList<>();
        for (int i = 0; i < 15; i++) {
            points.add(new GeoPoint(i % 2 == 0 ? 36.2 : 40.8, 35.0 + i * 0.45));
        }
        return points;
    }

    private static List<CircularZone> zones() {
        return List.of(
                zone(37.35, 35.6, 6), zone(37.35, 36.9, 19), zone(37.35, 38.2, 10),
                zone(37.35, 39.5, 15), zone(37.35, 40.8, 8),
                zone(39.65, 35.6, 14), zone(39.65, 36.9, 9), zone(39.65, 38.2, 18),
                zone(39.65, 39.5, 7), zone(39.65, 40.8, 12));
    }

    private static CircularZone zone(double lat, double lon, double radiusNm) {
        return new CircularZone(new GeoPoint(lat, lon), radiusNm);
    }

    // Özellik: 10 bölge + 15 noktalı görevde rota ve yakıt hesabı birlikte 5 saniyeyi aşmaz.
    @Test
    @Tag("REQ-PERF-01")
    @DisplayName("REQ-PERF-01: Rota + yakıt hesabı 5 saniyeden kısa sürer")
    void routeAndFuelCalculationFinishInTime() {
        long startNanos = System.nanoTime();

        RouteResult route = assertTimeout(Duration.ofSeconds(5), () -> {
            RouteResult planned = new RoutePlanner().plan(waypoints(), zones());
            calculate(planned);
            return planned;
        });

        long elapsedMillis = (System.nanoTime() - startNanos) / 1_000_000;
        long detouredLegs = route.legs().stream().filter(leg -> leg.path().size() > 2).count();
        System.out.printf("REQ-PERF-01: %d ms, %d bacağın %d tanesi dolambaçlı, toplam %.1f NM%n",
                elapsedMillis, route.legs().size(), detouredLegs, route.totalLengthNm());

        assertTrue(route.found());
        assertEquals(14, route.legs().size());
        // Senaryo anlamlı olsun: ızgara araması gerçekten çalışmalı
        assertTrue(detouredLegs > 0);
    }

    private static void calculate(RouteResult route) {
        List<Leg> legs = new ArrayList<>();
        for (int i = 0; i < route.legs().size(); i++) {
            LegPhase phase = i == route.legs().size() - 1 ? LegPhase.RETURN : LegPhase.OUTBOUND;
            legs.add(new Leg(route.legs().get(i).lengthNm(), phase));
        }
        AircraftPerformance aircraft = new AircraftPerformance(19000, 42000, 7000, 3000, 450);
        new MissionCalculator().calculate(
                new CalculationInput(aircraft, List.of(), legs, 15, 50, route.found()));
    }
}
