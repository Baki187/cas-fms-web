package com.casfms.aigen.domain;

import com.casfms.domain.FuelCalculation;
import jakarta.persistence.PrePersist;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("AI-AGENT")
class FuelCalculationAiGenTest {

    @Test
    @DisplayName("Hesaplanma zamanı boş olduğunda onCreate metodu zamanı otomatik olarak atar")
    void shouldSetCalculatedAtWhenNullOnCreate() throws Exception {
        FuelCalculation fuelCalculation = new FuelCalculation();
        assertThat(fuelCalculation.getCalculatedAt()).isNull();

        Method method = FuelCalculation.class.getDeclaredMethod("onCreate");
        method.setAccessible(true);
        method.invoke(fuelCalculation);

        assertThat(fuelCalculation.getCalculatedAt()).isNotNull();
        assertThat(fuelCalculation.getCalculatedAt()).isBeforeOrEqualTo(LocalDateTime.now());
    }

    @Test
    @DisplayName("Hesaplanma zamanı zaten dolu olduğunda onCreate metodu mevcut zamanı korur")
    void shouldNotOverwriteCalculatedAtWhenAlreadyPresentOnCreate() throws Exception {
        FuelCalculation fuelCalculation = new FuelCalculation();
        LocalDateTime existingTime = LocalDateTime.of(2020, 1, 1, 12, 0);
        fuelCalculation.setCalculatedAt(existingTime);

        Method method = FuelCalculation.class.getDeclaredMethod("onCreate");
        method.setAccessible(true);
        method.invoke(fuelCalculation);

        assertThat(fuelCalculation.getCalculatedAt()).isEqualTo(existingTime);
    }
}
