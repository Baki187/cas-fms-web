package com.casfms.calc;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class FuelFormulasTest {

    private static final double TOLERANCE = 0.01;

    @Tag("REQ-CALC-07")
    @DisplayName("REQ-CALC-07: Rezerv yakıt sefer yakıtının %10'u, en az 800 lb")
    @ParameterizedTest(name = "REQ-CALC-07: sefer {0} lb → rezerv {1} lb")
    @CsvSource({
            "7990, 800",  // %10 = 799 < 800 → alt sınır
            "8000, 800",  // %10 = 800 = alt sınır
            "8010, 801",  // %10 = 801 > 800
            "0,    800"   // %10 = 0 → alt sınır
    })
    void reserveFuel(double tripFuel, double expected) {
        assertEquals(expected, FuelFormulas.reserveFuel(tripFuel), TOLERANCE);
    }

    @Tag("REQ-CALC-03")
    @DisplayName("REQ-CALC-03: Yakıt akışı drag index ile artar")
    @ParameterizedTest(name = "REQ-CALC-03: taban {0}, DI {1} → {2} lb/saat")
    @CsvSource({
            "3000, 0,  3000",  // 3000 × (1 + 0 × 0,005) = taban akış
            "3000, 16, 3240"   // 3000 × (1 + 16 × 0,005) = 3000 × 1,08
    })
    void fuelFlow(double baseFlow, double dragIndex, double expected) {
        assertEquals(expected, FuelFormulas.fuelFlow(baseFlow, dragIndex), TOLERANCE);
    }
}
