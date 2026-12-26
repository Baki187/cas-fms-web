package com.casfms.agent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MethodSplitterTest {

    private static final String CODE = """
        package com.casfms.aigen.service;

        import java.util.List;
        import java.util.Map;

        class ATest {

            private final String shared = "}";

            /** Geçen test. */
            @Test
            void passes() {
                assertEquals("{", List.of("{").getFirst());
            }

            // 415 denemesi
            @ParameterizedTest
            @ValueSource(ints = {1, 2})
            void fails(int value) {
                assertEquals("}", Map.of());
            }

            void helper() {
            }
        }
        """;

    @Test
    @DisplayName("Geçmeyen metot, yorumu ve yalnızca onun kullandığı import çıkarılır; kalan kod aynıdır")
    void splitsMixedClass() {
        MethodSplitter.Split split = MethodSplitter.split(CODE, List.of("fails")).orElseThrow();

        assertEquals("""
            package com.casfms.aigen.service;

            import java.util.List;

            class ATest {

                private final String shared = "}";

                /** Geçen test. */
                @Test
                void passes() {
                    assertEquals("{", List.of("{").getFirst());
                }

                void helper() {
                }
            }
            """, split.kept());
        assertEquals(List.of("fails"), split.names());
        assertTrue(split.separated().contains("void fails(int value)"));
        assertTrue(split.separated().contains("void helper()"));
        assertTrue(!split.separated().contains("passes") && !split.separated().contains("java.util.List"));
    }

    @Test
    @DisplayName("Bölünmez: geçmeyen yoksa, hepsi geçmediyse veya hata bir test metoduna ait değilse")
    void doesNotSplit() {
        assertTrue(MethodSplitter.split(CODE, List.of()).isEmpty());
        assertTrue(MethodSplitter.split(CODE, List.of("passes", "fails")).isEmpty());
        assertTrue(MethodSplitter.split(CODE, List.of("fails", "helper")).isEmpty());
        assertTrue(MethodSplitter.split(CODE, List.of("")).isEmpty());
    }
}
