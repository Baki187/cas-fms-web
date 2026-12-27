package com.casfms.aigen.route;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.casfms.route.CircularZone;
import com.casfms.route.GeoPoint;
import com.casfms.route.RoutePlanner;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("AI-AGENT")
class RoutePlannerAiGenTest {

    private final RoutePlanner planner = new RoutePlanner();

    @Test
    @DisplayName("Bölge listesi null olduğunda IllegalArgumentException fırlatılır")
    void zonesNullThrowsException() {
        GeoPoint a = new GeoPoint(38.0, 38.0);
        GeoPoint b = new GeoPoint(39.0, 39.0);
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> planner.plan(List.of(a, b), null)
        );
        assertEquals("Bölge listesi boş olabilir ama null olamaz", ex.getMessage());
    }

    @Test
    @DisplayName("Nokta null olduğunda IllegalArgumentException fırlatılır")
    void pointNullThrowsException() {
        GeoPoint a = new GeoPoint(38.0, 38.0);
        List<GeoPoint> waypoints = new ArrayList<>();
        waypoints.add(a);
        waypoints.add(null);
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> planner.plan(waypoints, List.of())
        );
        assertEquals("Geçersiz koordinat: enlem -90..90, boylam -180..180 olmalıdır", ex.getMessage());
    }
}
