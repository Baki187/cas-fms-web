package com.casfms;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

/** Integration test: güncelleme uçları ve hata biçiminin kalan durumları. */
class AdminUpdateIT extends ApiTestSupport {

    @Test
    @Tag("REQ-INV-03")
    @Tag("REQ-INV-04")
    @Tag("REQ-INV-05")
    @Tag("REQ-INV-06")
    @DisplayName("REQ-INV-03..06: Güncelleme uçları yeni değeri kaydeder; başka kaydın benzersiz değeri → 409")
    void updates() throws Exception {
        MockHttpSession admin = sessionOf(ADMIN);

        long baseId = idOf(send(admin, post("/api/admin/air-bases"), """
            {"name": "Test Üssü", "icaoCode": "LTXX", "latitude": 39, "longitude": 35}"""));
        send(admin, put("/api/admin/air-bases/{id}", baseId), """
            {"name": "Yeni Üs", "icaoCode": "LTXX", "latitude": -90, "longitude": 180}""")
            .andExpect(status().isOk());
        send(admin, put("/api/admin/air-bases/{id}", baseId), """
            {"name": "Yeni Üs", "icaoCode": "LTAT", "latitude": 0, "longitude": 0}""")
            .andExpect(status().isConflict());
        send(admin, get("/api/admin/air-bases/{id}", baseId), null)
            .andExpect(jsonPath("$.name").value("Yeni Üs"))
            .andExpect(jsonPath("$.icaoCode").value("LTXX"));

        long squadronId = idOf(send(admin, post("/api/admin/squadrons"),
            "{\"name\": \"Test Filo\", \"airBaseId\": " + baseId + "}"));
        send(admin, put("/api/admin/squadrons/{id}", squadronId),
                "{\"name\": \"Yeni Filo\", \"airBaseId\": " + baseId + "}")
            .andExpect(status().isOk());
        send(admin, get("/api/admin/squadrons/{id}", squadronId), null)
            .andExpect(jsonPath("$.name").value("Yeni Filo"))
            .andExpect(jsonPath("$.airBaseName").value("Yeni Üs"));

        String type = """
            {"name": "%s", "category": "ATTACK", "emptyWeightLb": 19000, "mtowLb": 40000,
             "internalFuelLb": 7000, "baseFuelFlowLbPerHr": 3000, "cruiseSpeedKt": %d}""";
        long typeId = idOf(send(admin, post("/api/admin/aircraft-types"), type.formatted("Test Tipi", 450)));
        send(admin, put("/api/admin/aircraft-types/{id}", typeId), type.formatted("Test Tipi", 460))
            .andExpect(status().isOk());
        send(admin, put("/api/admin/aircraft-types/{id}", typeId), type.formatted("F-4E 2020", 460))
            .andExpect(status().isConflict());
        send(admin, get("/api/admin/aircraft-types/{id}", typeId), null)
            .andExpect(jsonPath("$.cruiseSpeedKt").value(460.0));

        String station = """
            {"stationNo": %d, "maxLoadLb": %d, "posX": 1, "posY": 2, "posZ": 3}""";
        long first = idOf(send(admin, post("/api/admin/aircraft-types/{id}/hardpoints", typeId),
            station.formatted(1, 500)));
        long second = idOf(send(admin, post("/api/admin/aircraft-types/{id}/hardpoints", typeId),
            station.formatted(2, 500)));
        send(admin, put("/api/admin/hardpoints/{id}", first), station.formatted(1, 900))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.maxLoadLb").value(900.0));
        send(admin, put("/api/admin/hardpoints/{id}", second), station.formatted(1, 500))
            .andExpect(status().isConflict());
        send(admin, delete("/api/admin/hardpoints/{id}", second), null).andExpect(status().isNoContent());
        send(admin, get("/api/admin/aircraft-types/{id}/hardpoints", typeId), null)
            .andExpect(jsonPath("$.length()").value(1));

        long aircraftId = idOf(send(admin, post("/api/admin/aircraft"), """
            {"tailNumber": "99-0001", "aircraftTypeId": %d, "squadronId": %d}""".formatted(typeId, squadronId)));
        send(admin, put("/api/admin/aircraft/{id}", aircraftId), """
            {"tailNumber": "99-0002", "aircraftTypeId": %d, "squadronId": %d}""".formatted(typeId, squadronId))
            .andExpect(status().isOk());
        send(admin, put("/api/admin/aircraft/{id}", aircraftId), """
            {"tailNumber": "91-0011", "aircraftTypeId": %d, "squadronId": %d}""".formatted(typeId, squadronId))
            .andExpect(status().isConflict());
        send(admin, get("/api/admin/aircraft/{id}", aircraftId), null)
            .andExpect(jsonPath("$.tailNumber").value("99-0002"));

        long threatId = idOf(send(admin, post("/api/admin/threat-types"), """
            {"name": "SA-Test", "engagementRadiusNm": 10}"""));
        send(admin, put("/api/admin/threat-types/{id}", threatId), """
            {"name": "SA-Test", "engagementRadiusNm": 12}""").andExpect(status().isOk());
        send(admin, put("/api/admin/threat-types/{id}", threatId), """
            {"name": "SA-6", "engagementRadiusNm": 12}""").andExpect(status().isConflict());
        send(admin, get("/api/admin/threat-types/{id}", threatId), null)
            .andExpect(jsonPath("$.engagementRadiusNm").value(12.0));
    }

    @Test
    @Tag("REQ-USER-03")
    @DisplayName("REQ-USER-03: ADMIN kendi hesabını askıya alamaz → 422")
    void selfSuspensionReturns422() throws Exception {
        MockHttpSession admin = sessionOf(ADMIN);
        String me = send(admin, get("/api/auth/me"), null).andReturn().getResponse().getContentAsString();

        send(admin, patch("/api/admin/users/{id}/status", objectMapper.readTree(me).get("id").asLong()), """
                {"active": false}""")
            .andExpect(status().isUnprocessableEntity())
            .andExpect(jsonPath("$.status").value(422))
            .andExpect(jsonPath("$.message").value("Kendi hesabınızı askıya alamazsınız"));
    }

    @Test
    @Tag("REQ-USER-02")
    @DisplayName("REQ-USER-02: Bilinmeyen rol veya bozuk JSON → 400, standart biçim")
    void unreadableBodyReturns400() throws Exception {
        MockHttpSession admin = sessionOf(ADMIN);

        send(admin, patch("/api/admin/users/1/role"), """
                {"role": "GENERAL"}""")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.fieldErrors.role").value("Geçersiz değer"));
        send(admin, patch("/api/admin/users/1/role"), "{bozuk")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));
    }
}
