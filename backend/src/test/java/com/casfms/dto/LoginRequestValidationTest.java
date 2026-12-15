package com.casfms.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

/**
 * Unit test: LoginRequest Bean Validation kuralları, Spring olmadan (REQ-AUTH-01).
 * Sınır değer analizi: geçerli aralık 6–10 hane → 5 / 6 / 10 / 11 hane denenir.
 */
@Tag("REQ-AUTH-01")
class LoginRequestValidationTest {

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

    private Set<ConstraintViolation<LoginRequest>> serviceNumberViolations(String serviceNumber) {
        return validator.validateProperty(new LoginRequest(serviceNumber, "Test1234!"), "serviceNumber");
    }

    @ParameterizedTest(name = "\"{0}\" → geçerli mi: {1}")
    @CsvSource(value = {
        "12345,       false",  // 5 hane: alt sınırın bir altı
        "123456,      true",   // 6 hane: alt sınır
        "1234567890,  true",   // 10 hane: üst sınır
        "12345678901, false",  // 11 hane: üst sınırın bir üstü
        "12a456,      false",  // rakam dışı karakter
        "'',          false"   // boş
    })
    @DisplayName("REQ-AUTH-01: Sicil no 6–10 haneli rakamlardan oluşmalı (sınır değerler)")
    void serviceNumberBoundaries(String serviceNumber, boolean expectedValid) {
        assertThat(serviceNumberViolations(serviceNumber).isEmpty()).isEqualTo(expectedValid);
    }

    @Test
    @DisplayName("REQ-AUTH-01: Boş sicil no yalnızca \"Sicil numarası zorunludur\" mesajını verir")
    void blankServiceNumberMessage() {
        assertThat(serviceNumberViolations(""))
            .extracting(ConstraintViolation::getMessage)
            .containsExactly("Sicil numarası zorunludur");
    }

    @Test
    @DisplayName("REQ-AUTH-01: Hatalı biçimli sicil no için biçim mesajı döner")
    void malformedServiceNumberMessage() {
        assertThat(serviceNumberViolations("12a456"))
            .extracting(ConstraintViolation::getMessage)
            .containsExactly("Sicil numarası 6–10 haneli rakamlardan oluşmalıdır");
    }

    @Test
    @DisplayName("REQ-AUTH-01: Boş parola geçersiz, \"Parola zorunludur\"")
    void blankPasswordIsInvalid() {
        var violations = validator.validateProperty(new LoginRequest("123456", ""), "password");

        assertThat(violations)
            .extracting(ConstraintViolation::getMessage)
            .containsExactly("Parola zorunludur");
    }
}
