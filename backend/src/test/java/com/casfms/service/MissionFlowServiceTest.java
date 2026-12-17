package com.casfms.service;

import static com.casfms.service.MissionFixtures.PLANNER_SN;
import static com.casfms.service.MissionFixtures.mission;
import static com.casfms.service.MissionFixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.casfms.domain.FuelCalculation;
import com.casfms.domain.Mission;
import com.casfms.domain.MissionReview;
import com.casfms.domain.MissionStatus;
import com.casfms.domain.ReviewDecision;
import com.casfms.domain.Role;
import com.casfms.domain.User;
import com.casfms.dto.ReviewRequest;
import com.casfms.exception.BusinessRuleException;
import com.casfms.exception.ForbiddenException;
import com.casfms.exception.NotFoundException;
import com.casfms.repository.FuelCalculationRepository;
import com.casfms.repository.MissionRepository;
import com.casfms.repository.MissionReviewRepository;

/**
 * Onay akışı birim testleri (REQ-FLOW-01..03, REQ-NOTIF-01). Repository ve bildirim servisi Mockito ile taklit.
 * Zaman değerleri sabittir: K5 yalnızca updatedAt ile calculatedAt'in sırasına bakar.
 *
 * <h2>Gönderme kararı — daraltılmış karar tablosu (REQ-FLOW-01, REQ-NOTIF-01)</h2>
 * <pre>
 * | Kural | K1 durum | K2 pilot | K3 hesap var | K4 UYGUN | K5 değişmedi | Sonuç                                        |
 * |-------|----------|----------|--------------|----------|--------------|----------------------------------------------|
 * | R1    | E        | E        | E            | E        | E            | PENDING_REVIEW + pilota bildirim             |
 * | R2    | H        | -        | -            | -        | -            | 422 "Görev bu durumda gönderilemez"          |
 * | R3    | E        | H        | -            | -        | -            | 422 "Göreve aktif bir pilot atanmalı"        |
 * | R4    | E        | E        | H            | -        | -            | 422 "Görev henüz hesaplanmadı"               |
 * | R5    | E        | E        | E            | H        | -            | 422 "Son hesap UYGUN DEĞİL..."               |
 * | R6    | E        | E        | E            | E        | H            | 422 "Görev son hesaptan sonra değişti..."    |
 * </pre>
 * "-" (önemsiz) hücreler testte bilerek H (sağlanmıyor) verilir: sonucu yalnızca ilk sağlanmayan koşulun
 * belirlediği, yani koşulların SIRAYLA denetlendiği de böylece gösterilir. R2–R6'da durum değişmez ve
 * bildirim kaydedilmez (verify never).
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT) // ortak kurulum her testte kullanılmıyor (K1–K5 sırası)
class MissionFlowServiceTest {

    private static final long MISSION_ID = 10L;
    private static final String PILOT_SN = "300001";
    private static final LocalDateTime T0 = LocalDateTime.of(2026, 12, 1, 10, 0);

    @Mock private MissionRepository missionRepository;
    @Mock private FuelCalculationRepository calculationRepository;
    @Mock private MissionReviewRepository reviewRepository;
    @Mock private NotificationService notificationService;
    @Mock private RoutePathJson routePathJson;
    @InjectMocks private MissionFlowService service;

    private User planner;
    private User pilot;
    private Mission mission;

    /** Tüm koşulları sağlayan görev: DRAFT, aktif pilot, UYGUN hesap, hesaptan sonra değişmemiş. */
    @BeforeEach
    void setUp() {
        planner = user(1L, PLANNER_SN, Role.PLANNER, true);
        pilot = user(2L, PILOT_SN, Role.PILOT, true);
        mission = mission(MISSION_ID, MissionStatus.DRAFT, planner);
        mission.setName("Görev Alfa");
        mission.setPilot(pilot);
        mission.setUpdatedAt(T0);
        when(missionRepository.findById(MISSION_ID)).thenReturn(Optional.of(mission));
        givenLatestCalculation(true, T0.plusMinutes(1));
        when(reviewRepository.save(any(MissionReview.class))).thenAnswer(inv -> inv.getArgument(0));
        when(reviewRepository.findByMissionIdOrderByCreatedAtDescIdDesc(MISSION_ID)).thenReturn(List.of());
    }

    private void givenLatestCalculation(boolean feasible, LocalDateTime calculatedAt) {
        FuelCalculation calc = new FuelCalculation();
        calc.setFeasible(feasible);
        calc.setCalculatedAt(calculatedAt);
        when(calculationRepository.findFirstByMissionIdOrderByCalculatedAtDescIdDesc(MISSION_ID))
            .thenReturn(Optional.of(calc));
    }

    /** Gönderim reddedilir: durum değişmez, bildirim oluşmaz. */
    private void assertSubmitFails(String message) {
        MissionStatus before = mission.getStatus();
        assertThatThrownBy(() -> service.submit(MISSION_ID, PLANNER_SN))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessage(message);
        assertThat(mission.getStatus()).isEqualTo(before);
        verify(notificationService, never()).notify(any(), any(), anyString());
    }

    // --- Gönder (REQ-FLOW-01) ---

    /** Karar tablosundaki E/H/- hücrelerini görev ve taklit verisine çevirir ("-" → H, bkz. sınıf açıklaması). */
    private void arrange(String k1, String k2, String k3, String k4, String k5) {
        mission.setStatus(holds(k1) ? MissionStatus.DRAFT : MissionStatus.PENDING_REVIEW);
        mission.setPilot(holds(k2) ? pilot : null);
        if (holds(k3)) {
            // K5 H: içerik hesaptan 1 dk sonra değişmiş; E: hesap içerikten 1 dk sonra
            givenLatestCalculation(holds(k4), holds(k5) ? T0.plusMinutes(1) : T0.minusMinutes(1));
        } else {
            when(calculationRepository.findFirstByMissionIdOrderByCalculatedAtDescIdDesc(MISSION_ID))
                .thenReturn(Optional.empty());
        }
    }

    private static boolean holds(String cell) {
        return cell.equals("E");
    }

    @ParameterizedTest(name = "{0}: K1={1} K2={2} K3={3} K4={4} K5={5} → {6}")
    @CsvSource({
        "R1, E, E, E, E, E, ''",
        "R2, H, -, -, -, -, Görev bu durumda gönderilemez",
        "R3, E, H, -, -, -, Göreve aktif bir pilot atanmalı",
        "R4, E, E, H, -, -, Görev henüz hesaplanmadı",
        "R5, E, E, E, H, -, 'Son hesap UYGUN DEĞİL, görev gönderilemez'",
        "R6, E, E, E, E, H, 'Görev son hesaptan sonra değişti, yeniden hesaplayın'"
    })
    @Tag("REQ-FLOW-01")
    @Tag("REQ-NOTIF-01")
    @DisplayName("REQ-FLOW-01, REQ-NOTIF-01: Gönderme kararı — daraltılmış karar tablosu (R1–R6)")
    void submitDecisionTable(String rule, String k1, String k2, String k3, String k4, String k5, String expectedError) {
        arrange(k1, k2, k3, k4, k5);
        MissionStatus before = mission.getStatus();

        if (expectedError.isEmpty()) { // R1
            service.submit(MISSION_ID, PLANNER_SN);
            assertThat(mission.getStatus()).isEqualTo(MissionStatus.PENDING_REVIEW);
            verify(notificationService).notify(pilot, mission, "Yeni görev: Görev Alfa");
        } else {                       // R2–R6
            assertThatThrownBy(() -> service.submit(MISSION_ID, PLANNER_SN))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage(expectedError);
            assertThat(mission.getStatus()).isEqualTo(before);
            verify(notificationService, never()).notify(any(), any(), anyString());
        }
    }

    @Test
    @Tag("REQ-FLOW-01")
    @DisplayName("REQ-FLOW-01 K1: REVISION_REQUESTED görev de gönderilebilir")
    void revisionRequestedIsSubmittable() {
        mission.setStatus(MissionStatus.REVISION_REQUESTED);
        service.submit(MISSION_ID, PLANNER_SN);
        assertThat(mission.getStatus()).isEqualTo(MissionStatus.PENDING_REVIEW);
    }

    @Test
    @Tag("REQ-FLOW-01")
    @DisplayName("REQ-FLOW-01 K2: Askıdaki kullanıcı veya PILOT rolünde olmayan kullanıcı pilot sayılmaz → 422")
    void k2InactiveOrNonPilot() {
        mission.setPilot(user(3L, "300003", Role.PILOT, false));
        assertSubmitFails(MissionFlowService.NO_ACTIVE_PILOT);

        mission.setPilot(user(4L, "200002", Role.PLANNER, true));
        assertSubmitFails(MissionFlowService.NO_ACTIVE_PILOT);
    }

    @Test
    @Tag("REQ-FLOW-01")
    @DisplayName("REQ-FLOW-01 K5: Sınır değer — updatedAt = calculatedAt gönderilir, 1 µs sonrası 422")
    void k5Boundary() {
        givenLatestCalculation(true, T0); // eşit: değişmemiş sayılır
        service.submit(MISSION_ID, PLANNER_SN);
        assertThat(mission.getStatus()).isEqualTo(MissionStatus.PENDING_REVIEW);

        mission.setStatus(MissionStatus.DRAFT);
        clearInvocations(notificationService);
        mission.setUpdatedAt(T0.plusNanos(1_000)); // hesaptan 1 mikrosaniye sonra değişmiş
        assertSubmitFails(MissionFlowService.CHANGED_AFTER_CALC);
    }

    @Test
    @Tag("REQ-FLOW-01")
    @DisplayName("REQ-FLOW-01: Durum geçişleri (gönder, revizyon, yeniden gönder, onayla) updatedAt'i değiştirmez")
    void statusTransitionsKeepUpdatedAt() {
        service.submit(MISSION_ID, PLANNER_SN);
        service.review(MISSION_ID, new ReviewRequest(ReviewDecision.REVISION, "Rota tehdide çok yakın"), PILOT_SN);
        service.submit(MISSION_ID, PLANNER_SN); // düzenlenmeden yeniden gönderim K5'e takılmaz
        service.review(MISSION_ID, new ReviewRequest(ReviewDecision.APPROVE, null), PILOT_SN);

        assertThat(mission.getStatus()).isEqualTo(MissionStatus.APPROVED);
        assertThat(mission.getUpdatedAt()).isEqualTo(T0);
    }

    @Test
    @Tag("REQ-FLOW-01")
    @DisplayName("REQ-FLOW-01: Başka planlamacının görevi → 403")
    void submitOtherPlanner() {
        assertThatThrownBy(() -> service.submit(MISSION_ID, "200002")).isInstanceOf(ForbiddenException.class);
    }

    // --- Pilot erişimi (REQ-FLOW-02) ---

    @Test
    @Tag("REQ-FLOW-02")
    @DisplayName("REQ-FLOW-02: Başka pilot → 403, kendi DRAFT görevi → 404")
    void pilotAccess() {
        mission.setStatus(MissionStatus.PENDING_REVIEW);
        assertThatThrownBy(() -> service.pilotGet(MISSION_ID, "300002"))
            .isInstanceOf(ForbiddenException.class)
            .hasMessage("Bu göreve erişim yetkiniz yok");

        mission.setStatus(MissionStatus.DRAFT);
        assertThatThrownBy(() -> service.pilotGet(MISSION_ID, PILOT_SN)).isInstanceOf(NotFoundException.class);
    }

    // --- Karar (REQ-FLOW-03) ---

    @Test
    @Tag("REQ-FLOW-03")
    @Tag("REQ-NOTIF-01")
    @DisplayName("REQ-FLOW-03, REQ-NOTIF-01: APPROVE → APPROVED, planlamacıya 'Görev onaylandı', updatedAt değişmez")
    void approve() {
        mission.setStatus(MissionStatus.PENDING_REVIEW);

        var response = service.review(MISSION_ID, new ReviewRequest(ReviewDecision.APPROVE, "  "), PILOT_SN);

        assertThat(mission.getStatus()).isEqualTo(MissionStatus.APPROVED);
        assertThat(mission.getUpdatedAt()).isEqualTo(T0);
        assertThat(response.note()).isNull(); // boş not saklanmaz
        verify(notificationService).notify(planner, mission, "Görev onaylandı: Görev Alfa");
    }

    @Test
    @Tag("REQ-FLOW-03")
    @Tag("REQ-NOTIF-01")
    @DisplayName("REQ-FLOW-03, REQ-NOTIF-01: REVISION → REVISION_REQUESTED, kırpılmış not, planlamacıya 'Revizyon talebi'")
    void revision() {
        mission.setStatus(MissionStatus.PENDING_REVIEW);

        var response = service.review(MISSION_ID,
            new ReviewRequest(ReviewDecision.REVISION, "  Rota tehdide çok yakın  "), PILOT_SN);

        assertThat(mission.getStatus()).isEqualTo(MissionStatus.REVISION_REQUESTED);
        assertThat(mission.getUpdatedAt()).isEqualTo(T0);
        assertThat(response.note()).isEqualTo("Rota tehdide çok yakın");
        assertThat(response.decision()).isEqualTo(ReviewDecision.REVISION);
        verify(notificationService).notify(planner, mission, "Revizyon talebi: Görev Alfa — Rota tehdide çok yakın");
    }

    @ParameterizedTest(name = "durum {0}")
    @EnumSource(value = MissionStatus.class, names = "PENDING_REVIEW", mode = EnumSource.Mode.EXCLUDE)
    @Tag("REQ-FLOW-03")
    @DisplayName("REQ-FLOW-03: PENDING_REVIEW dışındaki her durumda karar → 422")
    void reviewRequiresPendingReview(MissionStatus status) {
        mission.setStatus(status);
        assertThatThrownBy(() -> service.review(MISSION_ID, new ReviewRequest(ReviewDecision.APPROVE, null), PILOT_SN))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessage(MissionFlowService.NOT_IN_REVIEW);
        verify(reviewRepository, never()).save(any());
    }
}
