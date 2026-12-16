package com.casfms;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

/** Integration test: kullanıcı yönetimi (REQ-USER-01..03). */
class AdminUserIT extends ApiTestSupport {

    private static final String NEW_USER = """
        {"serviceNumber": "400001", "fullName": "Yeni Pilot", "rank": "Ütğm.", "role": "PILOT",
         "password": "Parola123!"}
        """;

    private long createUser(MockHttpSession admin) throws Exception {
        return idOf(send(admin, post("/api/admin/users"), NEW_USER)
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.passwordHash").doesNotExist())
            .andExpect(jsonPath("$.password").doesNotExist()));
    }

    @Test
    @Tag("REQ-USER-01")
    @DisplayName("REQ-USER-01: ADMIN yeni kullanıcı ekler, o kullanıcı giriş yapabilir")
    void createdUserCanLogIn() throws Exception {
        MockHttpSession admin = sessionOf(ADMIN);
        createUser(admin);

        login("400001", "Parola123!")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.role").value("PILOT"));

        send(admin, post("/api/admin/users"), NEW_USER)
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value(409))
            .andExpect(jsonPath("$.message").value("Bu sicil numarası zaten kayıtlı"));
    }

    @Test
    @Tag("REQ-USER-02")
    @DisplayName("REQ-USER-02: Rol değiştirilince audit-logs'ta kayıt görünür")
    void roleChangeAppearsInAuditLog() throws Exception {
        MockHttpSession admin = sessionOf(ADMIN);
        long id = createUser(admin);

        send(admin, patch("/api/admin/users/{id}/role", id), """
                {"role": "PLANNER"}""")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.role").value("PLANNER"));

        // En yeni kayıt en başta
        send(admin, get("/api/admin/audit-logs"), null)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].action").value("ROLE_CHANGED"))
            .andExpect(jsonPath("$[0].actorServiceNumber").value(ADMIN))
            .andExpect(jsonPath("$[0].targetServiceNumber").value("400001"))
            .andExpect(jsonPath("$[0].oldValue").value("PILOT"))
            .andExpect(jsonPath("$[0].newValue").value("PLANNER"));
    }

    @Test
    @Tag("REQ-USER-03")
    @Tag("REQ-AUTH-02")
    @DisplayName("REQ-USER-03, REQ-AUTH-02: Askıya alınan kullanıcı giriş yapamaz (403)")
    void suspendedUserCannotLogIn() throws Exception {
        MockHttpSession admin = sessionOf(ADMIN);
        long id = createUser(admin);

        send(admin, patch("/api/admin/users/{id}/status", id), """
                {"active": false}""")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.active").value(false));

        send(admin, get("/api/admin/audit-logs"), null)
            .andExpect(jsonPath("$[0].action").value("USER_SUSPENDED"));
        send(admin, get("/api/catalog/pilots"), null)
            .andExpect(jsonPath("$[?(@.id == " + id + ")]", hasSize(0)));

        login("400001", "Parola123!")
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.status").value(403))
            .andExpect(jsonPath("$.message").value("Hesap askıya alınmış"));
    }
}
