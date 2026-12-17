package com.casfms.service;

import static com.casfms.service.MissionFixtures.PLANNER_SN;
import static com.casfms.service.MissionFixtures.aircraft;
import static com.casfms.service.MissionFixtures.f16Type;
import static com.casfms.service.MissionFixtures.mission;
import static com.casfms.service.MissionFixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.casfms.calc.CalculationInput;
import com.casfms.calc.CalculationResult;
import com.casfms.calc.GeoUtils;
import com.casfms.calc.Leg;
import com.casfms.calc.LegPhase;
import com.casfms.calc.MissionCalculator;
import com.casfms.domain.Mission;
import com.casfms.domain.MissionStatus;
import com.casfms.domain.Role;
import com.casfms.domain.ThreatSite;
import com.casfms.domain.ThreatType;
import com.casfms.domain.Waypoint;
import com.casfms.domain.WaypointType;
import com.casfms.dto.CalculationResponse;
import com.casfms.exception.BusinessRuleException;
import com.casfms.repository.FuelCalculationRepository;
import com.casfms.repository.HardpointCompatibilityRepository;
import com.casfms.repository.MissionRepository;
import com.casfms.repository.WeatherSnapshotRepository;
import com.casfms.route.RoutePlanner;
import com.casfms.weather.WeatherClient;
import com.casfms.weather.WeatherData;
import com.casfms.weather.WeatherUnavailableException;
import com.fasterxml.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
class CalculationServiceTest {

    private static final long MISSION_ID = 10L;

    // Koordinatlar: LTAT ve iki kurgusal nokta (kısıtlı bölge yok)
    private static final double[] LTAT = {38.4353, 38.0909};
    private static final double[] IP = {38.2, 38.8};
    private static final double[] TARGET = {38.0, 39.5};
    private static final double[] TARGET2 = {37.8, 39.9};

    @Mock private MissionRepository missionRepository;
    @Mock private FuelCalculationRepository calculationRepository;
    @Mock private WeatherSnapshotRepository weatherSnapshotRepository;
    @Mock private HardpointCompatibilityRepository compatibilityRepository;
    @Mock private WeatherClient weatherClient;
    @Mock private MissionCalculator mockCalculator;

    /** RoutePlanner ve rota JSON'u gerçek; hesap motoru ya gerçek ya da taklit. */
    private CalculationService service(MissionCalculator calculator) {
        return new CalculationService(missionRepository, calculationRepository, weatherSnapshotRepository,
            compatibilityRepository, weatherClient, new RoutePlanner(), calculator,
            new RoutePathJson(new ObjectMapper()));
    }

    private static void addWaypoint(Mission mission, WaypointType type, double[] coordinate) {
        Waypoint waypoint = new Waypoint();
        waypoint.setSequenceNo(mission.getWaypoints().size() + 1);
        waypoint.setType(type);
        waypoint.setLatitude(coordinate[0]);
        waypoint.setLongitude(coordinate[1]);
        mission.addWaypoint(waypoint);
    }

    /** F-16C atanmış, BASE–IP–TARGET–BASE rotalı, 15 dk beklemeli DRAFT görev. */
    private Mission readyMission() {
        Mission mission = mission(MISSION_ID, MissionStatus.DRAFT, user(1L, PLANNER_SN, Role.PLANNER, true));
        mission.setAircraft(aircraft(20L, f16Type(1L)));
        mission.setLoiterMinutes(15);
        addWaypoint(mission, WaypointType.BASE, LTAT);
        addWaypoint(mission, WaypointType.IP, IP);
        addWaypoint(mission, WaypointType.TARGET, TARGET);
        addWaypoint(mission, WaypointType.BASE, LTAT);
        when(missionRepository.findById(MISSION_ID)).thenReturn(Optional.of(mission));
        return mission;
    }

    private static CalculationResult dummyResult() {
        return new CalculationResult(0, 0, 0, 0, 0, null, null, null, null, null, true, List.of());
    }

    private List<LegPhase> capturedPhases() {
        ArgumentCaptor<CalculationInput> input = ArgumentCaptor.forClass(CalculationInput.class);
        verify(mockCalculator).calculate(input.capture());
        return input.getValue().legs().stream().map(Leg::phase).toList();
    }

    @Test
    @Tag("REQ-WX-03")
    @DisplayName("REQ-WX-03: Hava durumu alınamazsa standart atmosfer, uyarı; hesap yine tamamlanır")
    void weatherFailureFallsBackToStandardAtmosphere() {
        readyMission();
        when(weatherClient.fetch(anyDouble(), anyDouble())).thenThrow(new WeatherUnavailableException("kapalı"));

        CalculationResponse response = service(new MissionCalculator()).calculate(MISSION_ID, PLANNER_SN);

        assertThat(response.fallbackUsed()).isTrue();
        assertThat(response.weather().windSpeedKt()).isZero();
        assertThat(response.weather().temperatureC()).isEqualTo(15);
        assertThat(response.weather().pressureHpa()).isEqualTo(1013.25);
        assertThat(response.warnings()).containsExactly("Hava durumu alınamadı, standart atmosfer kullanıldı");
        assertThat(response.requiredFuelLb()).isNotNull();
        verify(calculationRepository).save(any());
    }

    @Test
    @Tag("REQ-WX-01")
    @Tag("REQ-CALC-05")
    @DisplayName("REQ-WX-01, REQ-CALC-05: Rüzgâr 50 kt → F-16C yer hızı 400 kt (450 − 50)")
    void windReducesGroundSpeed() {
        readyMission();
        when(weatherClient.fetch(LTAT[0], LTAT[1])).thenReturn(new WeatherData(50, 90, 15, 1013.25));

        CalculationResponse response = service(new MissionCalculator()).calculate(MISSION_ID, PLANNER_SN);

        assertThat(response.groundSpeedKt()).isEqualTo(400);
        assertThat(response.fallbackUsed()).isFalse();
        assertThat(response.warnings()).isEmpty();
    }

    @Test
    @Tag("REQ-CALC-09")
    @DisplayName("REQ-CALC-09: [BASE, IP, TARGET, BASE] → yalnızca son bacak RETURN")
    void phasesWithSingleTarget() {
        readyMission();
        when(weatherClient.fetch(anyDouble(), anyDouble())).thenReturn(new WeatherData(0, 0, 15, 1013.25));
        when(mockCalculator.calculate(any())).thenReturn(dummyResult());

        service(mockCalculator).calculate(MISSION_ID, PLANNER_SN);

        assertThat(capturedPhases()).containsExactly(LegPhase.OUTBOUND, LegPhase.OUTBOUND, LegPhase.RETURN);
    }

    @Test
    @Tag("REQ-CALC-09")
    @DisplayName("REQ-CALC-09: [BASE, TARGET, IP, TARGET, BASE] → yalnızca ikinci TARGET'tan sonraki bacak RETURN")
    void phasesWithTwoTargets() {
        Mission mission = mission(MISSION_ID, MissionStatus.DRAFT, user(1L, PLANNER_SN, Role.PLANNER, true));
        mission.setAircraft(aircraft(20L, f16Type(1L)));
        addWaypoint(mission, WaypointType.BASE, LTAT);
        addWaypoint(mission, WaypointType.TARGET, TARGET);
        addWaypoint(mission, WaypointType.IP, IP);
        addWaypoint(mission, WaypointType.TARGET, TARGET2);
        addWaypoint(mission, WaypointType.BASE, LTAT);
        when(missionRepository.findById(MISSION_ID)).thenReturn(Optional.of(mission));
        when(weatherClient.fetch(anyDouble(), anyDouble())).thenReturn(new WeatherData(0, 0, 15, 1013.25));
        when(mockCalculator.calculate(any())).thenReturn(dummyResult());

        service(mockCalculator).calculate(MISSION_ID, PLANNER_SN);

        assertThat(capturedPhases())
            .containsExactly(LegPhase.OUTBOUND, LegPhase.OUTBOUND, LegPhase.OUTBOUND, LegPhase.RETURN);
    }

    @Test
    @Tag("REQ-CALC-11")
    @Tag("REQ-ROUTE-02")
    @DisplayName("REQ-CALC-11, REQ-ROUTE-02: Rota noktası bölgede → ROUTE_NOT_FOUND, POINT_IN_ZONE, düz bacaklar")
    void pointInZoneGivesRouteNotFound() {
        Mission mission = readyMission();
        ThreatType sa6 = new ThreatType();
        sa6.setId(1L);
        sa6.setName("SA-6");
        sa6.setEngagementRadiusNm(13);
        ThreatSite site = new ThreatSite();
        site.setThreatType(sa6);
        site.setLatitude(TARGET[0]); // hedefin tam üstü: nokta bölgenin içinde
        site.setLongitude(TARGET[1]);
        mission.addThreatSite(site);
        when(weatherClient.fetch(anyDouble(), anyDouble())).thenReturn(new WeatherData(0, 0, 15, 1013.25));

        CalculationResponse response = service(new MissionCalculator()).calculate(MISSION_ID, PLANNER_SN);

        assertThat(response.feasible()).isFalse();
        assertThat(response.reasons()).extracting(CalculationResponse.Coded::code).contains("ROUTE_NOT_FOUND");
        assertThat(response.routeFailure().code()).isEqualTo("POINT_IN_ZONE");
        assertThat(response.routeFailure().message()).isEqualTo("Rota noktası kısıtlı bölgenin içinde");
        // Bacaklar düz çizgi: path = [from, to], uzunluk haversine
        assertThat(response.route()).hasSize(3).allSatisfy(leg -> assertThat(leg.path()).hasSize(2));
        double firstLeg = GeoUtils.haversineNm(LTAT[0], LTAT[1], IP[0], IP[1]);
        assertThat(response.route().get(0).lengthNm()).isCloseTo(firstLeg, within(1e-9));
    }

    @Test
    @Tag("REQ-CALC-12")
    @DisplayName("REQ-CALC-12: Hesap ve hava durumu kaydedilir; Mission kaydedilmez, updatedAt değişmez")
    void calculationDoesNotSaveMission() {
        Mission mission = readyMission();
        var updatedAtBefore = mission.getUpdatedAt();
        when(weatherClient.fetch(anyDouble(), anyDouble())).thenReturn(new WeatherData(20, 90, 15, 1013.25));

        service(new MissionCalculator()).calculate(MISSION_ID, PLANNER_SN);

        verify(weatherSnapshotRepository).save(any());
        verify(calculationRepository).save(any());
        verify(missionRepository, never()).save(any());
        assertThat(mission.getUpdatedAt()).isEqualTo(updatedAtBefore);
    }

    @Test
    @Tag("REQ-CALC-11")
    @DisplayName("Uçak atanmamış görev hesaplanamaz → 422")
    void missingAircraftIsRejected() {
        Mission mission = readyMission();
        mission.setAircraft(null);

        assertThatThrownBy(() -> service(new MissionCalculator()).calculate(MISSION_ID, PLANNER_SN))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessage("Hesap için uçak ve geçerli rota gerekli");
        verify(calculationRepository, never()).save(any());
    }

    @Test
    @Tag("REQ-CALC-11")
    @DisplayName("Geçersiz rota (TARGET yok) hesaplanamaz → 422")
    void invalidRouteIsRejected() {
        Mission mission = readyMission();
        mission.getWaypoints().get(2).setType(WaypointType.IP);

        assertThatThrownBy(() -> service(new MissionCalculator()).calculate(MISSION_ID, PLANNER_SN))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessage("Hesap için uçak ve geçerli rota gerekli");
    }
}
