package com.casfms.agent;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class TautologyCheckTest {

    private static List<String> suspects(String body) {
        return TautologyCheck.suspects("class ATest {\n    private final User user = new User(\"Ali\", 7);\n"
            + "    @Test\n    void check() throws Exception {\n" + body + "\n    }\n"
            + "    void checkName(User u) { assertThat(u.name()).isEqualTo(\"Ali\"); }\n"
            + "    User copy(User u) { return new User(u.name(), u.age()); }\n}\n");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        // PR #1: insan incelemesinde bulunan iki gerçek test
        """
            List<RouteLegView> legs = List.of(leg);
            when(objectMapper.writeValueAsString(legs)).thenReturn("[{\\"lengthNm\\":5.5}]");
            String result = routePathJson.write(legs);
            assertThat(result).isNotNull();
            assertThat(result).contains("lengthNm");""",
        """
            RouteLegView.Point p1 = new RouteLegView.Point(10.0, 20.0);
            RouteLegView leg = new RouteLegView(p1, p1, 5.5, List.of(p1, p1));
            List<RouteLegView> expectedLegs = List.of(leg);
            when(objectMapper.readValue(eq(json), any(TypeReference.class))).thenReturn(expectedLegs);
            List<RouteLegView> result = routePathJson.read(json);
            assertThat(result).isNotNull().hasSize(1);
            assertThat(result.get(0).lengthNm()).isEqualTo(5.5);""",
        "when(repo.find(1)).thenReturn(user);\nassertThat(service.find(1)).isSameAs(user);",
        "when(repo.find(1)).thenReturn(user);\nassertEquals(user.name(), service.find(1).name());",
        "when(repo.find(1)).thenReturn(user);\nassertThat(service.find(1)).isEqualTo(new UserView(\"Ali\", 7));",
        "when(repo.find(1)).thenReturn(user);\nString expected = \"Ali\";\nassertEquals(expected, service.find(copy(user)).name());",
        "doReturn(user).when(repo).find(1);\nassertAll(() -> assertEquals(\"Ali\", service.find(1).name()));",
        "given(repo.exists(1)).willReturn(true);\nassertTrue(service.exists(1));",
        "Mission m = new Mission();\nm.setStatus(MissionStatus.DRAFT);\nwhen(repo.find(1)).thenReturn(m);\n"
            + "assertThat(service.find(1).status()).isEqualTo(MissionStatus.DRAFT);"
    })
    @DisplayName("Olası totoloji: beklenen değerlerin hepsi taklidin döndürdüğünden geliyor")
    void suspicious(String body) {
        assertEquals(List.of("check"), suspects(body));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        // taklit yok: gerçek nesneyle gidiş-dönüş
        "assertThat(json.read(json.write(legs))).usingRecursiveComparison().isEqualTo(legs);",
        // hata yolu
        "when(mapper.write(legs)).thenThrow(cause);\nassertThatThrownBy(() -> json.write(legs)).hasMessage(\"m\").hasCause(cause);",
        "when(repo.find(1)).thenReturn(user);\nassertThatThrownBy(() -> service.add(user)).hasMessage(\"Ali\");",
        "when(repo.find(1)).thenReturn(user);\nassertThrows(ConflictException.class, () -> service.add(user));",
        // beklenen değer taklitten değil, kodun kendisinden geliyor
        "when(repo.find(1)).thenReturn(user);\nassertThat(service.greeting(1)).isEqualTo(\"Merhaba Ali\");",
        "when(repo.find(1)).thenReturn(user);\nassertEquals(\"Ali\", service.find(1).name());\nassertEquals(14, service.twice(1));",
        "when(repo.all()).thenReturn(List.of(a, b));\nassertThat(service.active()).hasSize(1);",
        "when(repo.exists(1)).thenReturn(true);\nassertFalse(service.isFree(1));",
        "Mission m = new Mission(MissionStatus.DRAFT);\nwhen(repo.find(1)).thenReturn(m);\nservice.approve(1);\n"
            + "assertThat(m.getStatus()).isEqualTo(MissionStatus.APPROVED);",
        "when(repo.find(1)).thenReturn(user);\nassertThat(service.masked(1)).doesNotContain(\"Ali\");",
        // başka doğrulama da var
        "when(repo.find(1)).thenReturn(user);\nassertEquals(\"Ali\", service.find(1).name());\nverify(audit).log(1);",
        "when(repo.find(1)).thenReturn(user);\nassertEquals(\"Ali\", service.find(1).name());\ncheckName(other);"
    })
    @DisplayName("Uyarı yok: gerçek nesne, hata yolu, kodun ürettiği değer veya ek doğrulama")
    void notSuspicious(String body) {
        assertEquals(List.of(), suspects(body));
    }

    @Test
    @DisplayName("Ayrıştırılamayan kodda uyarı üretilmez")
    void invalidCode() {
        assertEquals(List.of(), TautologyCheck.suspects("class {"));
    }
}
