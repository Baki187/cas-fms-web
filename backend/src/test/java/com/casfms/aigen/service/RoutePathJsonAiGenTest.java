package com.casfms.aigen.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

import com.casfms.dto.RouteLegView;
import com.casfms.service.RoutePathJson;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

@Tag("AI-AGENT")
class RoutePathJsonAiGenTest {

    private ObjectMapper objectMapper;
    private RoutePathJson routePathJson;

    @BeforeEach
    void setUp() {
        objectMapper = mock(ObjectMapper.class);
        routePathJson = new RoutePathJson(objectMapper);
    }

    /** Spring Boot'un ObjectMapper'ı ile aynı yapılandırma (application.yml'de spring.jackson ayarı yok). */
    private static ObjectMapper springObjectMapper() {
        return Jackson2ObjectMapperBuilder.json()
                .featuresToDisable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS,
                        SerializationFeature.WRITE_DURATIONS_AS_TIMESTAMPS)
                .build();
    }

    @Test
    @DisplayName("Yazılan rota geri okunduğunda bütün bacaklar ve ara noktalar alan alan aynıdır")
    void writtenLegsAreReadBackUnchanged() {
        RoutePathJson realJson = new RoutePathJson(springObjectMapper());
        RouteLegView.Point base = new RouteLegView.Point(38.123456789, 27.05);
        RouteLegView.Point detour = new RouteLegView.Point(38.7, -0.1);
        RouteLegView.Point target = new RouteLegView.Point(-39.25, 28.333333333333332);
        List<RouteLegView> legs = List.of(
                new RouteLegView(base, target, 108.94, List.of(base, detour, target)),
                new RouteLegView(target, base, 97.5, List.of(target, base)));

        List<RouteLegView> result = realJson.read(realJson.write(legs));

        assertThat(result).usingRecursiveComparison().isEqualTo(legs);
    }

    @Test
    @DisplayName("Rota JSON'a çevrilirken hata alındığında IllegalStateException fırlatılmalıdır")
    void shouldThrowExceptionWhenWriteFails() throws Exception {
        List<RouteLegView> legs = List.of();
        JsonProcessingException cause = mock(JsonProcessingException.class);
        when(objectMapper.writeValueAsString(legs)).thenThrow(cause);

        assertThatThrownBy(() -> routePathJson.write(legs))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Rota JSON'a çevrilemedi")
                .hasCause(cause);
    }

    @Test
    @DisplayName("Okuma işleminde boş veya null JSON verildiğinde boş liste dönülmelidir")
    void shouldReturnEmptyListWhenJsonIsNullOrEqualToBlank() {
        assertThat(routePathJson.read(null)).isNotNull().isEmpty();
        assertThat(routePathJson.read("   ")).isNotNull().isEmpty();
    }

    @Test
    @DisplayName("Belgelenen biçimdeki JSON doğru alanlara okunur ve yeniden yazıldığında aynı JSON oluşur")
    void documentedJsonIsReadAndWrittenBackUnchanged() throws Exception {
        ObjectMapper realMapper = springObjectMapper();
        RoutePathJson realJson = new RoutePathJson(realMapper);
        // Biçim: RouteLegView Javadoc'u
        String json = """
                [{"from":{"lat":38.5,"lon":27.25},"to":{"lat":39.5,"lon":28.75},"lengthNm":93.4,
                  "path":[{"lat":38.5,"lon":27.25},{"lat":39.0,"lon":27.5},{"lat":39.5,"lon":28.75}]}]
                """;

        List<RouteLegView> legs = realJson.read(json);

        assertThat(legs).hasSize(1);
        RouteLegView leg = legs.get(0);
        assertThat(leg.from()).isEqualTo(new RouteLegView.Point(38.5, 27.25));
        assertThat(leg.to()).isEqualTo(new RouteLegView.Point(39.5, 28.75));
        assertThat(leg.lengthNm()).isEqualTo(93.4);
        assertThat(leg.path()).containsExactly(new RouteLegView.Point(38.5, 27.25),
                new RouteLegView.Point(39.0, 27.5), new RouteLegView.Point(39.5, 28.75));
        assertThat(realMapper.readTree(realJson.write(legs))).isEqualTo(realMapper.readTree(json));
    }

    @Test
    @DisplayName("JSON okunurken hata alındığında IllegalStateException fırlatılmalıdır")
    void shouldThrowExceptionWhenReadFails() throws Exception {
        String json = "hatali-json";
        JsonProcessingException cause = mock(JsonProcessingException.class);
        when(objectMapper.readValue(eq(json), any(com.fasterxml.jackson.core.type.TypeReference.class)))
                .thenThrow(cause);

        assertThatThrownBy(() -> routePathJson.read(json))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Kayıtlı rota okunamadı")
                .hasCause(cause);
    }
}
