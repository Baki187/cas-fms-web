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

import com.casfms.dto.RouteLegView;
import com.casfms.service.RoutePathJson;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

@Tag("AI-AGENT")
class RoutePathJsonAiGenTest {

    private ObjectMapper objectMapper;
    private RoutePathJson routePathJson;

    @BeforeEach
    void setUp() {
        objectMapper = mock(ObjectMapper.class);
        routePathJson = new RoutePathJson(objectMapper);
    }

    @Test
    @DisplayName("Rota nesne listesi başarıyla JSON formatına dönüştürülmelidir")
    void shouldWriteLegsSuccessfully() throws Exception {
        RouteLegView.Point p1 = new RouteLegView.Point(10.0, 20.0);
        RouteLegView.Point p2 = new RouteLegView.Point(11.0, 21.0);
        RouteLegView leg = new RouteLegView(p1, p2, 5.5, List.of(p1, p2));
        List<RouteLegView> legs = List.of(leg);

        when(objectMapper.writeValueAsString(legs)).thenReturn("[{\"lengthNm\":5.5}]");

        String result = routePathJson.write(legs);

        assertThat(result).isNotNull();
        assertThat(result).contains("lengthNm");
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
    @DisplayName("Geçerli JSON string ifadesi başarıyla rota listesine okunmalıdır")
    void shouldReadJsonSuccessfully() throws Exception {
        String json = "[{\"lengthNm\":5.5}]";
        RouteLegView.Point p1 = new RouteLegView.Point(10.0, 20.0);
        RouteLegView.Point p2 = new RouteLegView.Point(11.0, 21.0);
        RouteLegView leg = new RouteLegView(p1, p2, 5.5, List.of(p1, p2));
        List<RouteLegView> expectedLegs = List.of(leg);

        when(objectMapper.readValue(eq(json), any(com.fasterxml.jackson.core.type.TypeReference.class)))
                .thenReturn(expectedLegs);

        List<RouteLegView> result = routePathJson.read(json);

        assertThat(result).isNotNull().hasSize(1);
        assertThat(result.get(0).lengthNm()).isEqualTo(5.5);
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
