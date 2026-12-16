package com.casfms.dto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.casfms.domain.MunitionCategory;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

/** Unit test: mühimmat ağırlık ve drag index sınır değerleri. */
@Tag("REQ-INV-01")
class MunitionRequestValidationTest {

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

    private static MunitionRequest request(double weight, double drag) {
        return new MunitionRequest("Test", MunitionCategory.BOMB, weight, drag, null);
    }

    @ParameterizedTest(name = "weightLb {0} → geçerli mi: {1}")
    @CsvSource({"0, false", "0.1, true"})
    @DisplayName("REQ-INV-01: Ağırlık 0'dan büyük olmalıdır (sınır değerler)")
    void weightBoundaries(double weight, boolean expectedValid) {
        assertThat(validator.validateProperty(request(weight, 1), "weightLb").isEmpty()).isEqualTo(expectedValid);
    }

    @ParameterizedTest(name = "dragIndex {0} → geçerli mi: {1}")
    @CsvSource({"-1, false", "0, true"})
    @DisplayName("REQ-INV-01: Drag index 0 veya daha büyük olmalıdır (sınır değerler)")
    void dragIndexBoundaries(double drag, boolean expectedValid) {
        assertThat(validator.validateProperty(request(1, drag), "dragIndex").isEmpty()).isEqualTo(expectedValid);
    }
}
