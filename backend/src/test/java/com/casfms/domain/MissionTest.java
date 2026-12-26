package com.casfms.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Unit test: görev ve hesap zamanlarının sırası sistem saatine bağlı değildir (REQ-FLOW-01, K5).
 * FUTURE, saat geri alınmadan önce yazılmış bir zamanı temsil eder: şu anki saat ondan küçüktür.
 */
@Tag("REQ-FLOW-01")
class MissionTest {

    private static final LocalDateTime PAST = LocalDateTime.of(2020, 1, 1, 12, 0);
    private static final LocalDateTime FUTURE = LocalDateTime.of(2999, 1, 1, 12, 0);

    private final Mission mission = new Mission();

    @Test
    @DisplayName("REQ-FLOW-01: Saat geri gitse de hesap zamanı, görevin son değişikliğinden önce olamaz")
    void calculationIsNeverBeforeLastChange() {
        mission.setUpdatedAt(FUTURE);

        assertThat(mission.nextCalculationTime()).isEqualTo(FUTURE);
        assertThat(mission.getUpdatedAt()).as("hesap görevi değiştirmez").isEqualTo(FUTURE);
    }

    @Test
    @DisplayName("REQ-FLOW-01: Saat geri gitse de yeni hesap, önceki hesaptan eski görünmez")
    void calculationIsNeverBeforePreviousCalculation() {
        mission.setUpdatedAt(PAST);
        mission.setLatestCalculatedAt(FUTURE);

        assertThat(mission.nextCalculationTime()).isEqualTo(FUTURE);
    }

    @Test
    @DisplayName("REQ-FLOW-01: Saat geri gitse de hesaptan sonraki değişiklik, hesaptan sonra görünür")
    void changeAfterCalculationIsAlwaysLater() {
        mission.setUpdatedAt(PAST);
        mission.setLatestCalculatedAt(FUTURE);

        mission.touch();

        assertThat(mission.getUpdatedAt()).isAfter(FUTURE);
    }

    @Test
    @DisplayName("REQ-FLOW-01: Saat düzgün ilerlerken gerçek zaman kullanılır")
    void usesClockWhenItMovesForward() {
        mission.setUpdatedAt(PAST);
        mission.setLatestCalculatedAt(PAST);
        LocalDateTime before = Timestamps.now();

        LocalDateTime calculatedAt = mission.nextCalculationTime();
        mission.touch();

        assertThat(calculatedAt).isBetween(before, LocalDateTime.now());
        assertThat(mission.getUpdatedAt()).isAfter(calculatedAt)
            .isBefore(before.plusMinutes(1));
    }
}
