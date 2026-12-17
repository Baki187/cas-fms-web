package com.casfms.service;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casfms.domain.FuelCalculation;
import com.casfms.domain.Mission;
import com.casfms.domain.MissionReview;
import com.casfms.domain.MissionStatus;
import com.casfms.domain.ReviewDecision;
import com.casfms.domain.Role;
import com.casfms.domain.User;
import com.casfms.dto.CalculationResponse;
import com.casfms.dto.MissionDetailResponse;
import com.casfms.dto.MissionSummaryResponse;
import com.casfms.dto.PilotMissionDetailResponse;
import com.casfms.dto.ReviewRequest;
import com.casfms.dto.ReviewResponse;
import com.casfms.exception.BusinessRuleException;
import com.casfms.repository.FuelCalculationRepository;
import com.casfms.repository.MissionRepository;
import com.casfms.repository.MissionReviewRepository;

import lombok.RequiredArgsConstructor;

/**
 * Onay akışı (REQ-FLOW-01..03, REQ-NOTIF-01): planlamacı gönderir, pilot onaylar veya revizyon ister.
 *
 * Durum geçişleri Mission.updatedAt'i DEĞİŞTİRMEZ (touch() çağrılmaz): updatedAt yalnızca içerik değişikliğidir.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class MissionFlowService {

    static final String NOT_SUBMITTABLE = "Görev bu durumda gönderilemez";
    static final String NO_ACTIVE_PILOT = "Göreve aktif bir pilot atanmalı";
    static final String NOT_CALCULATED = "Görev henüz hesaplanmadı";
    static final String LAST_NOT_FEASIBLE = "Son hesap UYGUN DEĞİL, görev gönderilemez";
    static final String CHANGED_AFTER_CALC = "Görev son hesaptan sonra değişti, yeniden hesaplayın";
    static final String NOT_IN_REVIEW = "Bu görev incelemede değil";

    /** Pilotun görebildiği durumlar: taslak pilota görünmez (REQ-FLOW-02). */
    static final Set<MissionStatus> PILOT_VISIBLE = EnumSet.of(
        MissionStatus.PENDING_REVIEW, MissionStatus.APPROVED, MissionStatus.REVISION_REQUESTED);

    private final MissionRepository missionRepository;
    private final FuelCalculationRepository calculationRepository;
    private final MissionReviewRepository reviewRepository;
    private final NotificationService notificationService;
    private final RoutePathJson routePathJson;

    /**
     * Pilota gönder (REQ-FLOW-01). Koşullar SIRAYLA denetlenir, ilk sağlanmayan 422 döner:
     * K1 durum, K2 aktif pilot, K3 hesap var, K4 son hesap UYGUN, K5 hesaptan sonra içerik değişmedi.
     */
    public MissionDetailResponse submit(Long missionId, String serviceNumber) {
        Mission mission = MissionAccess.findOwned(missionRepository, missionId, serviceNumber);

        if (!MissionAccess.EDITABLE_STATUSES.contains(mission.getStatus())) {                   // K1
            throw new BusinessRuleException(NOT_SUBMITTABLE);
        }
        User pilot = mission.getPilot();
        if (pilot == null || pilot.getRole() != Role.PILOT || !pilot.isActive()) {             // K2
            throw new BusinessRuleException(NO_ACTIVE_PILOT);
        }
        FuelCalculation latest = calculationRepository
            .findFirstByMissionIdOrderByCalculatedAtDescIdDesc(mission.getId())
            .orElseThrow(() -> new BusinessRuleException(NOT_CALCULATED));                      // K3
        if (!latest.isFeasible()) {                                                             // K4
            throw new BusinessRuleException(LAST_NOT_FEASIBLE);
        }
        if (mission.getUpdatedAt().isAfter(latest.getCalculatedAt())) {                         // K5: updatedAt ≤ calculatedAt
            throw new BusinessRuleException(CHANGED_AFTER_CALC);
        }

        mission.setStatus(MissionStatus.PENDING_REVIEW);
        notificationService.notify(pilot, mission, "Yeni görev: " + mission.getName());
        return MissionDetailResponse.from(mission);
    }

    /** Planlamacı kendi görevinin inceleme geçmişini görür (sahiplik kuralı). */
    @Transactional(readOnly = true)
    public List<ReviewResponse> plannerReviews(Long missionId, String serviceNumber) {
        Mission mission = MissionAccess.findOwned(missionRepository, missionId, serviceNumber);
        return reviews(mission);
    }

    /** Pilotun görev listesi: yalnızca kendisine atanmış ve gönderilmiş görevler, yeniden eskiye (REQ-FLOW-02). */
    @Transactional(readOnly = true)
    public List<MissionSummaryResponse> pilotList(String serviceNumber) {
        return missionRepository.findByPilotServiceNumberAndStatusInOrderByCreatedAtDescIdDesc(serviceNumber, PILOT_VISIBLE)
            .stream()
            .map(MissionSummaryResponse::from)
            .toList();
    }

    /** Pilotun tek ekran detayı (REQ-FLOW-02, REQ-FLOW-05). Başkasının görevi 403, kendi taslağı 404. */
    @Transactional(readOnly = true)
    public PilotMissionDetailResponse pilotGet(Long missionId, String serviceNumber) {
        Mission mission = MissionAccess.findAssigned(missionRepository, missionId, serviceNumber);
        CalculationResponse latest = calculationRepository
            .findFirstByMissionIdOrderByCalculatedAtDescIdDesc(mission.getId())
            .map(c -> CalculationResponse.from(c, routePathJson.read(c.getRoutePathJson())))
            .orElse(null);
        return new PilotMissionDetailResponse(MissionDetailResponse.from(mission), latest, reviews(mission));
    }

    /**
     * Pilot kararı (REQ-FLOW-03). Not kuralları (REVISION'da ≥ 10, en fazla 500) ReviewRequest üzerinde
     * Bean Validation ile denetlenir → 400. Burada yalnızca erişim ve durum: PENDING_REVIEW değilse 422.
     */
    public ReviewResponse review(Long missionId, ReviewRequest request, String serviceNumber) {
        Mission mission = MissionAccess.findAssignedAnyStatus(missionRepository, missionId, serviceNumber);
        if (mission.getStatus() != MissionStatus.PENDING_REVIEW) {
            throw new BusinessRuleException(NOT_IN_REVIEW);
        }

        MissionReview review = new MissionReview();
        review.setMission(mission);
        review.setPilot(mission.getPilot());
        review.setDecision(request.decision());
        review.setNote(request.trimmedNote());
        reviewRepository.save(review);

        if (request.decision() == ReviewDecision.APPROVE) {
            mission.setStatus(MissionStatus.APPROVED);
            notificationService.notify(mission.getPlanner(), mission, "Görev onaylandı: " + mission.getName());
        } else {
            mission.setStatus(MissionStatus.REVISION_REQUESTED);
            notificationService.notify(mission.getPlanner(), mission,
                "Revizyon talebi: " + mission.getName() + " — " + review.getNote());
        }
        return ReviewResponse.from(review);
    }

    private List<ReviewResponse> reviews(Mission mission) {
        return reviewRepository.findByMissionIdOrderByCreatedAtDescIdDesc(mission.getId()).stream()
            .map(ReviewResponse::from)
            .toList();
    }
}
