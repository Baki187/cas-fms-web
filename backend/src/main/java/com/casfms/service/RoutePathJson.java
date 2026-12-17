package com.casfms.service;

import java.util.List;

import org.springframework.stereotype.Component;

import com.casfms.dto.RouteLegView;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;

/** fuel_calculation.route_path_json okuma/yazma (Jackson). Biçim: {@link RouteLegView} listesi. */
@Component
@RequiredArgsConstructor
public class RoutePathJson {

    private static final TypeReference<List<RouteLegView>> TYPE = new TypeReference<>() {
    };

    private final ObjectMapper objectMapper;

    public String write(List<RouteLegView> legs) {
        try {
            return objectMapper.writeValueAsString(legs);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Rota JSON'a çevrilemedi", ex);
        }
    }

    public List<RouteLegView> read(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, TYPE);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Kayıtlı rota okunamadı", ex);
        }
    }
}
