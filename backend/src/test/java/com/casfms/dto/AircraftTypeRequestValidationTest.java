package com.casfms.dto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.casfms.domain.AircraftCategory;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

/** Unit test: MTOW > boş ağırlık kuralı, sınır değer analizi. */
@Tag("REQ-INV-03")
class AircraftTypeRequestValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    @ParameterizedTest(name = "boş ağırlık 19000, MTOW {0} → geçerli mi: {1}")
    @CsvSource({
        "18999, false",
        "19000, false",
        "19001, true"
    })
    @DisplayName("REQ-INV-03: MTOW boş ağırlıktan büyük olmalıdır (sınır değerler)")
    void mtowBoundaries(double mtow, boolean expectedValid) {
        var request = new AircraftTypeRequest("Test Tipi", AircraftCategory.MULTIROLE,
            19000.0, mtow, 7000.0, 3000.0, 450.0, null);

        var violations = validator.validate(request);

        assertThat(violations.isEmpty()).isEqualTo(expectedValid);
        if (!expectedValid) {
            assertThat(violations).singleElement().satisfies(v -> {
                assertThat(v.getPropertyPath()).hasToString("mtowLb");
                assertThat(v.getMessage()).isEqualTo("Azami kalkış ağırlığı boş ağırlıktan büyük olmalıdır");
            });
        }
    }
}
