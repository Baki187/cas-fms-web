package com.casfms.service;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casfms.domain.FuelCalculation;
import com.casfms.domain.Mission;
import com.casfms.domain.MissionReview;
import com.casfms.domain.MissionStatus;
import com.casfms.domain.ReviewDecision;
import com.casfms.dto.CalculationResponse;
import com.casfms.dto.MissionDetailResponse;
import com.casfms.exception.BusinessRuleException;
import com.casfms.repository.FuelCalculationRepository;
import com.casfms.repository.MissionRepository;
import com.casfms.repository.MissionReviewRepository;

import lombok.RequiredArgsConstructor;

/**
 * Uçuş kartı (kneeboard) PDF'i (REQ-KNEE-01). Yalnızca görevin atanmış pilotu ve yalnızca APPROVED görev için.
 * Başkasının görevi 403; APPROVED olmayan her durum (DRAFT dahil) 422.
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
        LocalDateTime approvedAt = reviewRepository.findByMissionIdOrderByCreatedAtDescIdDesc(mission.getId()).stream()
            .filter(r -> r.getDecision() == ReviewDecision.APPROVE)
            .map(MissionReview::getCreatedAt)
            .findFirst()
            .orElse(null);
        return pdfGenerator.generate(
            MissionDetailResponse.from(mission),
            CalculationResponse.from(calculation, routePathJson.read(calculation.getRoutePathJson())),
            approvedAt);
    }
}
