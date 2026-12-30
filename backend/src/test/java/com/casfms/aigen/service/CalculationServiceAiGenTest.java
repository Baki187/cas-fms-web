package com.casfms.aigen.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.casfms.calc.MissionCalculator;
import com.casfms.domain.Aircraft;
import com.casfms.domain.AircraftType;
import com.casfms.domain.Mission;
import com.casfms.domain.MissionStatus;
import com.casfms.domain.Role;
import com.casfms.domain.User;
import com.casfms.domain.Waypoint;
import com.casfms.domain.WaypointType;
import com.casfms.dto.CalculationResponse;
import com.casfms.repository.FuelCalculationRepository;
import com.casfms.repository.HardpointCompatibilityRepository;
import com.casfms.repository.MissionRepository;
import com.casfms.repository.WeatherSnapshotRepository;
import com.casfms.route.RoutePlanner;
import com.casfms.service.CalculationService;
import com.casfms.service.RoutePathJson;
import com.casfms.weather.WeatherClient;
import com.fasterxml.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
@Tag("AI-AGENT")
class CalculationServiceAiGenTest {

    private static final long MISSION_ID = 20L;
    private static final String PLANNER_SN = "PLN-999";
    private static final double[] LTAT = {38.4353, 38.0909};
    private static final double[] TARGET = {38.0, 39.5};

    @Mock private MissionRepository missionRepository;
    @Mock private FuelCalculationRepository calculationRepository;
    @Mock private WeatherSnapshotRepository weatherSnapshotRepository;
    @Mock private HardpointCompatibilityRepository compatibilityRepository;
    @Mock private WeatherClient weatherClient;

    private CalculationService service() {
        return new CalculationService(missionRepository, calculationRepository, weatherSnapshotRepository,
            compatibilityRepository, weatherClient, new RoutePlanner(), new MissionCalculator(),
            new RoutePathJson(new ObjectMapper()));
    }

    @Test
    @DisplayName("Hava durumu servisi null döndüğünde standart atmosfer kullanılır ve fallback true olur")
    void weatherServiceReturnsNullFallsBackToStandardAtmosphere() {
        Mission mission = new Mission();
        mission.setId(MISSION_ID);
        mission.setStatus(MissionStatus.DRAFT);
        
        User planner = new User();
        planner.setServiceNumber(PLANNER_SN);
        planner.setRole(Role.PLANNER);
        planner.setActive(true);
        mission.setPlanner(planner);
        
        AircraftType type = new AircraftType();
        type.setEmptyWeightLb(15000);
        type.setMtowLb(37500);
        type.setInternalFuelLb(7000);
        type.setBaseFuelFlowLbPerHr(4000);
        type.setCruiseSpeedKt(450);
        
        Aircraft aircraft = new Aircraft();
        aircraft.setAircraftType(type);
        mission.setAircraft(aircraft);

        Waypoint w1 = new Waypoint();
        w1.setType(WaypointType.BASE);
        w1.setLatitude(LTAT[0]);
        w1.setLongitude(LTAT[1]);
        mission.addWaypoint(w1);

        Waypoint w2 = new Waypoint();
        w2.setType(WaypointType.TARGET);
        w2.setLatitude(TARGET[0]);
        w2.setLongitude(TARGET[1]);
        mission.addWaypoint(w2);

        Waypoint w3 = new Waypoint();
        w3.setType(WaypointType.BASE);
        w3.setLatitude(LTAT[0]);
        w3.setLongitude(LTAT[1]);
        mission.addWaypoint(w3);

        when(missionRepository.findById(MISSION_ID)).thenReturn(Optional.of(mission));
        when(weatherClient.fetch(anyDouble(), anyDouble())).thenReturn(null);

        CalculationResponse response = service().calculate(MISSION_ID, PLANNER_SN);

        assertThat(response).isNotNull();
        assertThat(response.fallbackUsed()).isTrue();
        assertThat(response.weather()).isNotNull();
        assertThat(response.weather().temperatureC()).isEqualTo(15.0);
    }
}
