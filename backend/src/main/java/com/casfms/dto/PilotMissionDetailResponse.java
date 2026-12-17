package com.casfms.dto;

import java.util.List;

/**
 * Pilotun tek ekran görev detayı (REQ-FLOW-02, REQ-FLOW-05): görev (uçak, yükleme, rota noktaları, kısıtlı
 * bölgeler), son hesap (tüm değerler, rota, hava durumu, uyarılar) ve inceleme geçmişi (yeniden eskiye).
 * Görev gönderilmiş olduğundan son hesap her zaman vardır; yine de veri bozulmasına karşı null olabilir.
 */
public record PilotMissionDetailResponse(
    MissionDetailResponse mission,
    CalculationResponse latestCalculation,
    List<ReviewResponse> reviews
) {
}
