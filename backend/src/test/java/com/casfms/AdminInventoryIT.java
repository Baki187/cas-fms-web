package com.casfms;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;

import com.casfms.repository.AircraftTypeRepository;
import com.casfms.repository.HardpointRepository;

/** Integration test: envanter, katalog ve erişim kuralları. */
class AdminInventoryIT extends ApiTestSupport {

    @Autowired private AircraftTypeRepository aircraftTypeRepository;
    @Autowired private HardpointRepository hardpointRepository;

    private static String munition(String name, double weight) {
        return """
            {"name": "%s", "category": "BOMB", "weightLb": %s, "dragIndex": 5}
            """.formatted(name, weight);
    }

    @Test
    @Tag("REQ-INV-01")
    @DisplayName("REQ-INV-01: Mühimmat CRUD akışı; aynı ad → 409, geçersiz ağırlık → 400")
    void munitionCrud() throws Exception {
        MockHttpSession admin = sessionOf(ADMIN);

        long id = idOf(send(admin, post("/api/admin/munitions"), munition("Test Bombası", 750))
            .andExpect(status().isCreated()));

        send(admin, post("/api/admin/munitions"), munition("Test Bombası", 750))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value(409));

        send(admin, post("/api/admin/munitions"), munition("Ağırlıksız", 0))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.fieldErrors.weightLb").value("Ağırlık 0'dan büyük olmalıdır"));

        send(admin, put("/api/admin/munitions/{id}", id), munition("Test Bombası", 800))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.weightLb").value(800.0));
        send(admin, get("/api/admin/munitions/{id}", id), null)
            .andExpect(jsonPath("$.weightLb").value(800.0));

        send(admin, delete("/api/admin/munitions/{id}", id), null).andExpect(status().isNoContent());
        send(admin, get("/api/admin/munitions/{id}", id), null).andExpect(status().isNotFound());
    }

    @Test
    @Tag("REQ-INV-02")
    @DisplayName("REQ-INV-02: Admin'in tanımladığı uyumluluk planlamacının listesine hemen yansır")
    void compatibilityIsVisibleToPlanner() throws Exception {
        MockHttpSession admin = sessionOf(ADMIN);
        MockHttpSession planner = sessionOf(PLANNER);

        long f16c = aircraftTypeRepository.findAll().stream()
            .filter(t -> t.getName().equals("F-16C Blok 50")).findFirst().orElseThrow().getId();
        long station3 = hardpointRepository.findByAircraftTypeIdOrderByStationNo(f16c).stream()
            .filter(h -> h.getStationNo() == 3).findFirst().orElseThrow().getId();
        long munitionId = idOf(send(admin, post("/api/admin/munitions"), munition("Yeni Kayıt", 500))
            .andExpect(status().isCreated()));

        List<Long> ids = new ArrayList<>();
        String current = send(admin, get("/api/admin/hardpoints/{id}/compatibility", station3), null)
            .andReturn().getResponse().getContentAsString();
        objectMapper.readTree(current).forEach(node -> ids.add(node.get("id").asLong()));
        ids.add(munitionId);

        send(admin, put("/api/admin/hardpoints/{id}/compatibility", station3), "{\"munitionIds\": " + ids + "}")
            .andExpect(status().isOk());

        String stationNames = "$.hardpoints[?(@.hardpoint.stationNo == 3)].compatibleMunitions[*].name";
        send(planner, get("/api/catalog/aircraft-types/{id}", f16c), null)
            .andExpect(status().isOk())
            .andExpect(jsonPath(stationNames, hasItem("Yeni Kayıt")))
            .andExpect(jsonPath(stationNames, hasItem("Mk-84")));

        // Liste tamamen değişir; olmayan id → 404 ve liste aynı kalır
        send(admin, put("/api/admin/hardpoints/{id}/compatibility", station3), """
                {"munitionIds": [999999]}""")
            .andExpect(status().isNotFound());
        send(admin, put("/api/admin/hardpoints/{id}/compatibility", station3),
                "{\"munitionIds\": [" + munitionId + "]}")
            .andExpect(status().isOk());
        send(planner, get("/api/catalog/aircraft-types/{id}", f16c), null)
            .andExpect(jsonPath(stationNames, hasItem("Yeni Kayıt")))
            .andExpect(jsonPath(stationNames, not(hasItem("Mk-84"))));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({PLANNER, PILOT})
    @Tag("REQ-AUTH-03")
    @DisplayName("REQ-AUTH-03: PLANNER ve PILOT admin uçlarına 403, katalog uçlarına 200 alır")
    void nonAdminAccess(String serviceNumber) throws Exception {
        MockHttpSession session = sessionOf(serviceNumber);

        for (String path : List.of("users", "audit-logs", "munitions", "aircraft-types", "air-bases",
                "squadrons", "aircraft", "threat-types")) {
            send(session, get("/api/admin/" + path), null)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
        }
        send(session, post("/api/admin/munitions"), munition("Yetkisiz", 1)).andExpect(status().isForbidden());

        for (String path : List.of("aircraft", "munitions", "threat-types", "air-bases", "pilots")) {
            send(session, get("/api/catalog/" + path), null).andExpect(status().isOk());
        }
        long typeId = aircraftTypeRepository.findAll().get(0).getId();
        send(session, get("/api/catalog/aircraft-types/{id}", typeId), null).andExpect(status().isOk());
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({
        "/api/admin/munitions/999999",
        "/api/admin/aircraft-types/999999",
        "/api/admin/aircraft-types/999999/hardpoints",
        "/api/admin/hardpoints/999999/compatibility",
        "/api/catalog/aircraft-types/999999",
        "/api/boyle-bir-adres-yok"
    })
    @DisplayName("Olmayan kayıt veya adres → 404 ve standart hata biçimi")
    void unknownIdReturns404(String path) throws Exception {
        send(sessionOf(ADMIN), get(path), null)
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.message").isNotEmpty())
            .andExpect(jsonPath("$.fieldErrors").isMap());
    }

    @Test
    @Tag("REQ-INV-03")
    @Tag("REQ-INV-04")
    @Tag("REQ-INV-05")
    @Tag("REQ-INV-06")
    @DisplayName("REQ-INV-03..06: Üs/filo/tip/uçak/istasyon/tehdit ekleme, benzersizlik ve bağlı kayıt silme kuralları")
    void inventoryRules() throws Exception {
        MockHttpSession admin = sessionOf(ADMIN);

        String base = """
            {"name": "Test Üssü", "icaoCode": "LTXX", "latitude": 39.0, "longitude": 35.0}""";
        long baseId = idOf(send(admin, post("/api/admin/air-bases"), base).andExpect(status().isCreated()));
        send(admin, post("/api/admin/air-bases"), base).andExpect(status().isConflict());

        long squadronId = idOf(send(admin, post("/api/admin/squadrons"),
            "{\"name\": \"Test Filo\", \"airBaseId\": " + baseId + "}").andExpect(status().isCreated()));

        String type = """
            {"name": "Test Tipi", "category": "ATTACK", "emptyWeightLb": 19000, "mtowLb": %d,
             "internalFuelLb": 7000, "baseFuelFlowLbPerHr": 3000, "cruiseSpeedKt": 450}""";
        send(admin, post("/api/admin/aircraft-types"), type.formatted(19000))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.mtowLb")
                .value("Azami kalkış ağırlığı boş ağırlıktan büyük olmalıdır"));
        long typeId = idOf(send(admin, post("/api/admin/aircraft-types"), type.formatted(40000))
            .andExpect(status().isCreated()));

        String station = """
            {"stationNo": 1, "maxLoadLb": 500, "posX": 0, "posY": 0, "posZ": 0}""";
        long stationId = idOf(send(admin, post("/api/admin/aircraft-types/{id}/hardpoints", typeId), station)
            .andExpect(status().isCreated()));
        send(admin, post("/api/admin/aircraft-types/{id}/hardpoints", typeId), station)
            .andExpect(status().isConflict());

        long aircraftId = idOf(send(admin, post("/api/admin/aircraft"), """
            {"tailNumber": "99-0001", "aircraftTypeId": %d, "squadronId": %d}""".formatted(typeId, squadronId))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.airBaseName").value("Test Üssü")));

        // Bağlı kaydı olanlar silinemez
        send(admin, delete("/api/admin/air-bases/{id}", baseId), null).andExpect(status().isConflict());
        send(admin, delete("/api/admin/squadrons/{id}", squadronId), null).andExpect(status().isConflict());
        send(admin, delete("/api/admin/aircraft-types/{id}", typeId), null).andExpect(status().isConflict());

        // Bağımlılık sırasıyla silinebilir; tipin istasyonu tiple birlikte gider
        send(admin, delete("/api/admin/aircraft/{id}", aircraftId), null).andExpect(status().isNoContent());
        send(admin, delete("/api/admin/aircraft-types/{id}", typeId), null).andExpect(status().isNoContent());
        send(admin, get("/api/admin/hardpoints/{id}/compatibility", stationId), null)
            .andExpect(status().isNotFound());
        send(admin, delete("/api/admin/squadrons/{id}", squadronId), null).andExpect(status().isNoContent());
        send(admin, delete("/api/admin/air-bases/{id}", baseId), null).andExpect(status().isNoContent());

        long threatId = idOf(send(admin, post("/api/admin/threat-types"), """
            {"name": "SA-Test", "engagementRadiusNm": 10}""").andExpect(status().isCreated()));
        send(admin, post("/api/admin/threat-types"), """
            {"name": "SA-Test", "engagementRadiusNm": 10}""").andExpect(status().isConflict());
        send(admin, delete("/api/admin/threat-types/{id}", threatId), null).andExpect(status().isNoContent());
    }
}
