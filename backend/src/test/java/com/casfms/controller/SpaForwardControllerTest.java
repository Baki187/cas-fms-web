package com.casfms.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import com.casfms.config.SecurityConfig;

/**
 * Unit test (Surefire): SPA yollarının index.html'e forward edilmesi ve
 * oturumsuz /api isteklerinin 401 alması.
 */
@WebMvcTest(SpaForwardController.class)
@Import(SecurityConfig.class)
class SpaForwardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("GET /login girişsiz index.html'e forward edilir")
    void loginIsForwardedToIndex() throws Exception {
        mockMvc.perform(get("/login"))
            .andExpect(status().isOk())
            .andExpect(forwardedUrl("/index.html"));
    }

    @Test
    @DisplayName("Çok seviyeli SPA yolu (/missions/5) index.html'e forward edilir")
    void nestedPathIsForwardedToIndex() throws Exception {
        mockMvc.perform(get("/missions/5"))
            .andExpect(status().isOk())
            .andExpect(forwardedUrl("/index.html"));
    }

    @Test
    @DisplayName("Oturumsuz /api isteği 401 döner, giriş sayfasına yönlendirilmez")
    void protectedApiReturns401() throws Exception {
        mockMvc.perform(get("/api/missions"))
            .andExpect(status().isUnauthorized());
    }
}
