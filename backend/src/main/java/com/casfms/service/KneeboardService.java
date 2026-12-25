package com.casfms.service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casfms.domain.FuelCalculation;
import com.casfms.domain.Mission;
import com.casfms.domain.MissionReview;
import com.casfms.domain.MissionStatus;
import com.casfms.domain.ReviewDecision;
import com.casfms.dto.CalculationResponse;
import com.casfms.dto.KneeboardResponse;
import com.casfms.dto.MissionDetailResponse;
import com.casfms.exception.BusinessRuleException;
import com.casfms.repository.FuelCalculationRepository;
import com.casfms.repository.MissionRepository;
import com.casfms.repository.MissionReviewRepository;

import lombok.RequiredArgsConstructor;

/**
 * Uçuş kartı (kneeboard) PDF'i (REQ-KNEE-01) ve pilotun uçuş kartları listesi (REQ-KNEE-02).
 * Yalnızca görevin atanmış pilotu ve yalnızca APPROVED görev için. PDF isteğinde başkasının görevi 403; APPROVED olmayan her durum (DRAFT dahil) 422.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class KneeboardService {

    static final String NOT_APPROVED = "Uçuş kartı yalnızca onaylanmış görevler için üretilir";

    private final MissionRepository missionRepository;
    private final FuelCalculationRepository calculationRepository;
    private final MissionReviewRepository reviewRepository;
    private final RoutePathJson routePathJson;
    private final KneeboardPdfGenerator pdfGenerator;

    public byte[] kneeboard(Long missionId, String serviceNumber) {
        Mission mission = MissionAccess.findAssignedAnyStatus(missionRepository, missionId, serviceNumber);
        if (mission.getStatus() != MissionStatus.APPROVED) {
            throw new BusinessRuleException(NOT_APPROVED);
        }
        // Onaylı görev gönderilirken hesaplanmış olmak zorundadır (REQ-FLOW-01 K3); yoksa veri tutarsızdır.
        FuelCalculation calculation = calculationRepository
            .findFirstByMissionIdOrderByCalculatedAtDescIdDesc(mission.getId())
            .orElseThrow(() -> new IllegalStateException("Onaylı görevin hesabı yok: " + mission.getId()));
        return pdfGenerator.generate(
            MissionDetailResponse.from(mission),
            CalculationResponse.from(calculation, routePathJson.read(calculation.getRoutePathJson())),
            approvedAt(mission));
    }

    /** Pilota atanmış APPROVED görevler, son onaylanan başta (REQ-KNEE-02). */
    public List<KneeboardResponse> list(String serviceNumber) {
        return missionRepository
            .findByPilotServiceNumberAndStatusInOrderByCreatedAtDescIdDesc(serviceNumber, Set.of(MissionStatus.APPROVED))
            .stream()
            .map(m -> KneeboardResponse.from(m, approvedAt(m), calculationRepository
                .findFirstByMissionIdOrderByCalculatedAtDescIdDesc(m.getId()).orElse(null)))
            .sorted(Comparator.comparing(KneeboardResponse::approvedAt,
                Comparator.nullsLast(Comparator.reverseOrder())))
            .toList();
    }

    private LocalDateTime approvedAt(Mission mission) {
        return reviewRepository
            .findFirstByMissionIdAndDecisionOrderByCreatedAtDescIdDesc(mission.getId(), ReviewDecision.APPROVE)
            .map(MissionReview::getCreatedAt)
            .orElse(null);
    }
}
