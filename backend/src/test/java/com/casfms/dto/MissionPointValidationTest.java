package com.casfms.dto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.casfms.domain.WaypointType;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

/** Unit test: rota noktası koordinat sınırları (sınır değerler dahildir). */
@Tag("REQ-MSN-05")
class MissionPointValidationTest {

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

    @ParameterizedTest(name = "enlem {0} → geçerli mi: {1}")
    @CsvSource({"-90, true", "90, true", "-90.0001, false", "90.0001, false"})
    @DisplayName("REQ-MSN-05: Enlem −90..90 sınırları dahildir")
    void latitudeBoundaries(double latitude, boolean expectedValid) {
        var point = new WaypointRequest(WaypointType.BASE, latitude, 0.0);
        assertThat(validator.validate(point).isEmpty()).isEqualTo(expectedValid);
    }

    @ParameterizedTest(name = "boylam {0} → geçerli mi: {1}")
    @CsvSource({"-180, true", "180, true", "-180.0001, false", "180.0001, false"})
    @DisplayName("REQ-MSN-05: Boylam −180..180 sınırları dahildir")
    void longitudeBoundaries(double longitude, boolean expectedValid) {
        var point = new WaypointRequest(WaypointType.BASE, 0.0, longitude);
        assertThat(validator.validate(point).isEmpty()).isEqualTo(expectedValid);
    }
}
