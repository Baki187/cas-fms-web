package com.casfms.dto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

/** Unit test: yeni parola uzunluğunun sınır değerleri. */
@Tag("REQ-USER-06")
class PasswordChangeRequestValidationTest {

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

    // Sınır: en az 8 karakter → 7 geçersiz, 8 geçerli (0: boş metin de aynı mesajı alır)
    @ParameterizedTest(name = "{0} karakter → geçerli mi: {1}")
    @CsvSource({"0, false", "7, false", "8, true", "9, true"})
    @DisplayName("REQ-USER-06: Yeni parola en az 8 karakter olmalıdır (sınır değerler)")
    void newPasswordLengthBoundaries(int length, boolean expectedValid) {
        String password = "x".repeat(length);

        var violations = validator.validateProperty(
            new PasswordChangeRequest("Test1234!", password, password), "newPassword");

        assertThat(violations.isEmpty()).isEqualTo(expectedValid);
        assertThat(violations).allSatisfy(v ->
            assertThat(v.getMessage()).isEqualTo("Parola en az 8 karakter olmalıdır"));
    }
}
