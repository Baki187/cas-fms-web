package com.casfms.agent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class WeakTestCheckTest {

    private static String testClass(String body) {
        return "class ATest {\n    @Test\n    void conflict() throws Exception {\n" + body + "\n    }\n"
            + "    void checkMessage(ErrorResponse body) { assertThat(body.message()).isEqualTo(\"m\"); }\n}\n";
    }

    @ParameterizedTest
    @ValueSource(strings = {
        // insan incelemesinde reddedilen ilk gerçek test
        "assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);\nassertThat(response.getBody()).isNotNull();",
        "assertThat(response.getBody()).as(\"gövde\").isNotNull();",
        "assertNotNull(response.getBody());\nassertEquals(HttpStatus.CONFLICT, response.getStatusCode());",
        "assertEquals(409, response.getStatusCode().value());",
        "int status = response.getStatusCode().value();\nassertEquals(409, status);",
        "assertTrue(response.getStatusCode().is4xxClientError());",
        "assertTrue(response.getBody() != null);",
        "assertThat(result.getResponse().getStatus()).isEqualTo(409);",
        "mockMvc.perform(get(\"/x\")).andExpect(status().isConflict());",
        "mockMvc.perform(get(\"/x\")).andExpect(status().isConflict()).andExpect(jsonPath(\"$.message\").exists());",
        "handler.handle(ex);",
        "// assertThat(body.message()).isEqualTo(\"m\");\nassertThat(body).isNotNull();"
    })
    @DisplayName("Zayıf: yalnızca null değil veya HTTP durum kodu kontrolü")
    void weak(String body) {
        List<String> problems = WeakTestCheck.problems(testClass(body), 0);
        assertEquals(1, problems.size());
        assertTrue(problems.getFirst().startsWith("conflict(): içerik doğrulaması yok"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);\nassertThat(response.getBody().message()).isEqualTo(\"m\");",
        "assertThat(response.getBody()).isNotNull().extracting(ErrorResponse::message).isEqualTo(\"m\");",
        "assertThat(response).isEqualTo(ResponseEntity.status(HttpStatus.CONFLICT).body(expected));",
        "assertThat(response.getBody().status()).isEqualTo(409);",
        "assertThat(mission.getStatus()).isEqualTo(MissionStatus.APPROVED);",
        "mockMvc.perform(get(\"/x\")).andExpect(status().isConflict()).andExpect(jsonPath(\"$.message\").value(\"m\"));",
        "assertAll(() -> assertEquals(\"m\", body.message()));",
        "verify(repository).save(user);",
        "assertThatThrownBy(() -> service.run()).isInstanceOf(NotFoundException.class).hasMessage(\"m\");",
        "checkMessage(response.getBody());"
    })
    @DisplayName("Güçlü: en az bir içerik doğrulaması var (yardımcı metottaki de sayılır)")
    void strong(String body) {
        assertEquals(List.of(), WeakTestCheck.problems(testClass(body), 0));
    }

    @Test
    @DisplayName("Doğrulama sayısı: her kontrol sayılır; öncekinden azsa zayıf, eşit veya çoksa değil")
    void assertionCountMustNotDecrease() {
        String two = "class A { @Test void a() { assertThat(b.message()).isNotNull().isEqualTo(\"m\"); } }";
        assertEquals(2, WeakTestCheck.assertionCount(two));
        assertEquals(List.of(), WeakTestCheck.problems(two, 2));
        assertTrue(WeakTestCheck.problems(two, 3).getFirst().contains("önceki denemede 3, şimdi 2"));
    }

    @Test
    @DisplayName("Sınıftaki tek zayıf test bile bildirilir")
    void everyTestIsChecked() {
        String code = """
            class A {
                @Test void strong() { assertEquals("m", b.message()); }
                @ParameterizedTest void weak() { assertNotNull(b); }
            }
            """;
        List<String> problems = WeakTestCheck.problems(code, 0);
        assertEquals(1, problems.size());
        assertTrue(problems.getFirst().startsWith("weak()"));
    }
}
