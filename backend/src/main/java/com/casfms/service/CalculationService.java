package com.casfms.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casfms.calc.AircraftPerformance;
import com.casfms.calc.CalculationInput;
import com.casfms.calc.CalculationResult;
import com.casfms.calc.FeasibilityReason;
import com.casfms.calc.GeoUtils;
import com.casfms.calc.Leg;
import com.casfms.calc.LegPhase;
import com.casfms.calc.MissionCalculator;
import com.casfms.calc.StationLoad;
import com.casfms.domain.AircraftType;
import com.casfms.domain.FuelCalculation;
import com.casfms.domain.Mission;
import com.casfms.domain.MissionLoadout;
import com.casfms.domain.Timestamps;
import com.casfms.domain.Waypoint;
import com.casfms.domain.WaypointType;
import com.casfms.domain.WeatherSnapshot;
import com.casfms.dto.CalculationHistoryResponse;
import com.casfms.dto.CalculationResponse;
import com.casfms.dto.CalculationSummaryResponse;
import com.casfms.dto.PageResponse;
import com.casfms.dto.RouteLegView;
import com.casfms.exception.BusinessRuleException;
import com.casfms.exception.InvalidFieldException;
import com.casfms.exception.NotFoundException;
import com.casfms.repository.FuelCalculationRepository;
import com.casfms.repository.HardpointCompatibilityRepository;
import com.casfms.repository.MissionRepository;
import com.casfms.repository.WeatherSnapshotRepository;
import com.casfms.route.CircularZone;
import com.casfms.route.GeoPoint;
import com.casfms.route.RoutePlanner;
import com.casfms.route.RouteResult;
import com.casfms.weather.WeatherClient;
import com.casfms.weather.WeatherData;

import lombok.RequiredArgsConstructor;

/**
 * "Hesapla" (REQ-CALC-11, REQ-CALC-12, REQ-ROUTE-04, REQ-WX-01..03). Bu sınıf yalnızca veriyi toplar ve
 * kaydeder: rota RoutePlanner'da, yakıt ve uygunluk MissionCalculator'da hesaplanır; formül burada yazılmaz.
 *
 * Hesap kaydı görevi DEĞİŞTİRMEZ: Mission kaydedilmez, updatedAt ilerlemez. Faz 5'te
 * "hesaptan sonra görev değişti mi?" kontrolü updatedAt ≤ calculatedAt ile yapılır;
 * sıra sistem saatine güvenmez (Mission.touch, Mission.nextCalculationTime).
 */
@Service
@RequiredArgsConstructor
@Transactional
public class CalculationService {

    static final String PRECONDITION = "Hesap için uçak ve geçerli rota gerekli";
    static final String INVALID_DATE_RANGE = "Bitiş tarihi başlangıç tarihinden önce olamaz";

    /** Tarih filtresi verilmediğinde kullanılan, tüm kayıtları kapsayan sınırlar. */
    private static final LocalDate MIN_DATE = LocalDate.of(1970, 1, 1);
    private static final LocalDate MAX_DATE = LocalDate.of(9999, 12, 31);
    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "calculatedAt", "id");

    private static final Logger log = LoggerFactory.getLogger(CalculationService.class);

    private final MissionRepository missionRepository;
    private final FuelCalculationRepository calculationRepository;
    private final WeatherSnapshotRepository weatherSnapshotRepository;
    private final HardpointCompatibilityRepository compatibilityRepository;
    private final WeatherClient weatherClient;
    private final RoutePlanner routePlanner;
    private final MissionCalculator missionCalculator;
    private final RoutePathJson routePathJson;

    /** Durum kısıtı yoktur: incelemedeki veya onaylı görev de yeniden hesaplanabilir. */
    public CalculationResponse calculate(Long missionId, String serviceNumber) {
        Mission mission = MissionAccess.findOwned(missionRepository, missionId, serviceNumber);
        List<Waypoint> waypoints = mission.getWaypoints();
        if (mission.getAircraft() == null
                || RouteRules.violation(waypoints.stream().map(Waypoint::getType).toList()).isPresent()) {
            throw new BusinessRuleException(PRECONDITION);
        }

        // 1–2. Kısıtlı bölgeler ve rota (güvenlik payı RoutePlanner içinde eklenir, REQ-ROUTE-01)
        List<GeoPoint> points = waypoints.stream()
            .map(w -> new GeoPoint(w.getLatitude(), w.getLongitude()))
            .toList();
        List<CircularZone> zones = mission.getThreatSites().stream()
            .map(s -> new CircularZone(new GeoPoint(s.getLatitude(), s.getLongitude()),
                s.getThreatType().getEngagementRadiusNm()))
            .toList();
        RouteResult route = routePlanner.plan(points, zones);

        // 3. Hava durumu: kalkış üssünün koordinatı
        WeatherSnapshot weather = fetchWeather(points.get(0));

        // 4. Bacaklar: bulunan rotanın uzunlukları, yoksa düz mesafe (REQ-ROUTE-04)
        List<RouteLegView> legViews = route.found() ? foundLegs(route) : straightLegs(points);
        List<Leg> legs = legs(waypoints, legViews);

        // 5–6. Yükler ve hesap
        AircraftType type = mission.getAircraft().getAircraftType();
        CalculationResult result = missionCalculator.calculate(new CalculationInput(
            new AircraftPerformance(type.getEmptyWeightLb(), type.getMtowLb(), type.getInternalFuelLb(),
                type.getBaseFuelFlowLbPerHr(), type.getCruiseSpeedKt()),
            loads(mission), legs, mission.getLoiterMinutes(), weather.getWindSpeedKt(), route.found()));

        // 7. Kayıt (REQ-CALC-12, REQ-WX-02). Mission kaydedilmez.
        weatherSnapshotRepository.save(weather);
        FuelCalculation calculation = toEntity(mission, weather, result, route, legViews);
        calculationRepository.save(calculation);
        return CalculationResponse.from(calculation, legViews);
    }

    @Transactional(readOnly = true)
    public List<CalculationSummaryResponse> history(Long missionId, String serviceNumber) {
        Mission mission = MissionAccess.findOwned(missionRepository, missionId, serviceNumber);
        return calculationRepository.findByMissionIdOrderByCalculatedAtDescIdDesc(mission.getId()).stream()
            .map(CalculationSummaryResponse::from)
            .toList();
    }

    /** Planlamacının tüm görevlerindeki hesaplar, yeniden eskiye (REQ-CALC-14). from ve to dahil; null filtre uygulanmaz. */
    @Transactional(readOnly = true)
    public PageResponse<CalculationHistoryResponse> plannerHistory(String serviceNumber, Boolean feasible,
                                                                   LocalDate from, LocalDate to, int page, int size) {
        LocalDate first = from == null ? MIN_DATE : from;
        LocalDate last = to == null ? MAX_DATE : to;
        if (from != null && to != null && to.isBefore(from)) {
            throw new InvalidFieldException("to", INVALID_DATE_RANGE);
        }
        return PageResponse.from(calculationRepository
            .findPlannerHistory(serviceNumber, feasible, first.atStartOfDay(), last.plusDays(1).atStartOfDay(),
                PageRequest.of(page, size, NEWEST_FIRST))
            .map(CalculationHistoryResponse::from));
    }

    @Transactional(readOnly = true)
    public CalculationResponse latest(Long missionId, String serviceNumber) {
        Mission mission = MissionAccess.findOwned(missionRepository, missionId, serviceNumber);
        FuelCalculation calculation = calculationRepository.findFirstByMissionIdOrderByCalculatedAtDescIdDesc(mission.getId())
            .orElseThrow(() -> new NotFoundException("Bu görev için henüz hesap yapılmadı"));
        return CalculationResponse.from(calculation, routePathJson.read(calculation.getRoutePathJson()));
    }

    /** Servis ne olursa olsun hesap tamamlanır: hata → standart atmosfer (REQ-WX-03). */
    private WeatherSnapshot fetchWeather(GeoPoint base) {
        WeatherData data;
        boolean fallbackUsed = false;
        try {
            data = weatherClient.fetch(base.lat(), base.lon());
            if (data == null) {
                throw new IllegalStateException("Hava durumu servisi boş cevap döndü");
            }
        } catch (RuntimeException ex) { // sözleşme WeatherUnavailableException; her ihtimale karşı hepsi
            log.warn("Hava durumu alınamadı, standart atmosfer kullanılıyor: {}", ex.getMessage());
            data = WeatherData.STANDARD_ATMOSPHERE;
            fallbackUsed = true;
        }
        WeatherSnapshot snapshot = new WeatherSnapshot();
        snapshot.setWindSpeedKt(data.windSpeedKt());
        snapshot.setWindDirectionDeg(data.windDirectionDeg());
        snapshot.setTemperatureC(data.temperatureC());
        snapshot.setPressureHpa(data.pressureHpa());
        snapshot.setFetchedAt(Timestamps.now());
        snapshot.setFallbackUsed(fallbackUsed);
        return snapshot;
    }

    private static List<RouteLegView> foundLegs(RouteResult route) {
        return route.legs().stream()
            .map(leg -> new RouteLegView(point(leg.from()), point(leg.to()), leg.lengthNm(),
                leg.path().stream().map(CalculationService::point).toList()))
            .toList();
    }

    /** Rota bulunamadı: bacaklar düz çizgi, uzunluk haversine (REQ-CALC-04). */
    private static List<RouteLegView> straightLegs(List<GeoPoint> points) {
        List<RouteLegView> legs = new ArrayList<>();
        for (int i = 1; i < points.size(); i++) {
            GeoPoint from = points.get(i - 1);
            GeoPoint to = points.get(i);
            double length = GeoUtils.haversineNm(from.lat(), from.lon(), to.lat(), to.lon());
            legs.add(new RouteLegView(point(from), point(to), length, List.of(point(from), point(to))));
        }
        return legs;
    }

    /** Faz: SON TARGET noktasından başlayan bacaklar RETURN, öncekiler OUTBOUND (REQ-CALC-09). */
    static List<Leg> legs(List<Waypoint> waypoints, List<RouteLegView> legViews) {
        int lastTarget = -1;
        for (int i = 0; i < waypoints.size(); i++) {
            if (waypoints.get(i).getType() == WaypointType.TARGET) {
                lastTarget = i;
            }
        }
        List<Leg> legs = new ArrayList<>();
        for (int i = 0; i < legViews.size(); i++) { // bacak i: nokta i → nokta i+1
            legs.add(new Leg(legViews.get(i).lengthNm(), i >= lastTarget ? LegPhase.RETURN : LegPhase.OUTBOUND));
        }
        return legs;
    }

    /** İstasyon yükleri; uyumluluk her hesapta yeniden okunur (yönetici sonradan değiştirmiş olabilir). */
    private List<StationLoad> loads(Mission mission) {
        return mission.getLoadouts().stream()
            .sorted(Comparator.comparingInt(l -> l.getHardpoint().getStationNo()))
            .map(this::load)
            .toList();
    }

    private StationLoad load(MissionLoadout loadout) {
        boolean compatible = compatibilityRepository.existsByHardpointIdAndMunitionId(
            loadout.getHardpoint().getId(), loadout.getMunition().getId());
        return new StationLoad(loadout.getHardpoint().getStationNo(), loadout.getHardpoint().getMaxLoadLb(),
            loadout.getMunition().getWeightLb(), loadout.getMunition().getDragIndex(), compatible);
    }

    private FuelCalculation toEntity(Mission mission, WeatherSnapshot weather, CalculationResult result,
                                     RouteResult route, List<RouteLegView> legViews) {
        FuelCalculation c = new FuelCalculation();
        c.setMission(mission);
        c.setWeatherSnapshot(weather);
        c.setTotalDragIndex(result.totalDragIndex());
        c.setGrossWeightLb(result.grossWeightLb());
        c.setFuelFlow(result.fuelFlowLbPerHr());
        c.setGroundSpeedKt(result.groundSpeedKt());
        c.setRouteLengthNm(result.routeLengthNm());
        c.setTripFuelLb(result.tripFuelLb());
        c.setReserveFuelLb(result.reserveFuelLb());
        c.setRequiredFuelLb(result.requiredFuelLb());
        c.setBingoFuelLb(result.bingoFuelLb());
        c.setJokerFuelLb(result.jokerFuelLb());
        c.setFeasible(result.feasible());
        c.setReasons(result.reasons().stream().map(FeasibilityReason::name).collect(Collectors.joining("\n")));
        c.setRouteFailure(route.failure());
        c.setRoutePathJson(routePathJson.write(legViews));
        c.setCalculatedAt(mission.nextCalculationTime());
        return c;
    }

    private static RouteLegView.Point point(GeoPoint p) {
        return new RouteLegView.Point(p.lat(), p.lon());
    }
}
