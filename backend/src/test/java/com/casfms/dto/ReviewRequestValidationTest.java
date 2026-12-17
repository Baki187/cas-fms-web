package com.casfms.dto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.casfms.domain.ReviewDecision;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

/**
 * Unit test: ReviewRequest kuralları, Spring olmadan (REQ-FLOW-03).
 * Sınır değer analizi: REVISION notu kırpıldıktan sonra ≥ 10 karakter; her iki kararda not en fazla 500 karakter.
 */
@Tag("REQ-FLOW-03")
class ReviewRequestValidationTest {

    private static final String MIN_MESSAGE = "Revizyon gerekçesi en az 10 karakter olmalıdır";
    private static final String MAX_MESSAGE = "Not en fazla 500 karakter olabilir";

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

    /** alan adı → mesaj */
    private Map<String, String> errors(ReviewDecision decision, String note) {
        return validator.validate(new ReviewRequest(decision, note)).stream()
            .collect(Collectors.toMap(v -> v.getPropertyPath().toString(), v -> v.getMessage()));
    }

    /** açıklama, karar, not, beklenen "note" hatası (null → geçerli) */
    static Stream<Arguments> noteCases() {
        return Stream.of(
            arguments("REVISION, 9 karakter (alt sınırın bir altı)", ReviewDecision.REVISION, "a".repeat(9), MIN_MESSAGE),
            arguments("REVISION, 10 karakter (alt sınır)", ReviewDecision.REVISION, "a".repeat(10), null),
            arguments("REVISION, \"   \" + 9 karakter + \"   \" (kırpılınca 9)", ReviewDecision.REVISION,
                "   " + "a".repeat(9) + "   ", MIN_MESSAGE),
            arguments("REVISION, \"   \" + 10 karakter + \"   \" (kırpılınca 10)", ReviewDecision.REVISION,
                "   " + "a".repeat(10) + "   ", null),
            arguments("REVISION, yalnızca boşluk", ReviewDecision.REVISION, " ".repeat(12), MIN_MESSAGE),
            arguments("REVISION, null", ReviewDecision.REVISION, null, MIN_MESSAGE),
            arguments("APPROVE, null", ReviewDecision.APPROVE, null, null),
            arguments("APPROVE, kısa not", ReviewDecision.APPROVE, "Tamam", null),
            arguments("REVISION, 500 karakter (üst sınır)", ReviewDecision.REVISION, "a".repeat(500), null),
            arguments("REVISION, 501 karakter (üst sınırın bir üstü)", ReviewDecision.REVISION, "a".repeat(501), MAX_MESSAGE),
            arguments("APPROVE, 500 karakter (üst sınır)", ReviewDecision.APPROVE, "a".repeat(500), null),
            arguments("APPROVE, 501 karakter (üst sınırın bir üstü)", ReviewDecision.APPROVE, "a".repeat(501), MAX_MESSAGE));
    }

    @ParameterizedTest(name = "{0} → {3}")
    @MethodSource("noteCases")
    @DisplayName("REQ-FLOW-03: Revizyon notu sınır değerleri (kırpma, zorunluluk, en fazla 500)")
    void noteBoundaries(String description, ReviewDecision decision, String note, String expectedError) {
        Map<String, String> errors = errors(decision, note);
        if (expectedError == null) {
            assertThat(errors).isEmpty();
        } else {
            assertThat(errors).containsExactly(Map.entry("note", expectedError));
        }
    }

    @Test
    @DisplayName("REQ-FLOW-03: Karar zorunlu")
    void decisionRequired() {
        assertThat(errors(null, null)).containsExactly(Map.entry("decision", "Karar zorunludur"));
    }
}
