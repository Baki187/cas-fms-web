package com.casfms;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.http.Cookie;

/**
 * API integration testlerinin ortak yardımcıları (gerçek PostgreSQL, tam güvenlik zinciri).
 * Her test @Transactional: sonunda geri alınır.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
abstract class ApiTestSupport extends IntegrationTestBase {

    protected static final String PASSWORD = "Test1234!";
    protected static final String ADMIN = "100001";
    protected static final String PLANNER = "200001";
    protected static final String PILOT = "300001";

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    protected ResultActions login(String serviceNumber, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"serviceNumber": "%s", "password": "%s"}
                """.formatted(serviceNumber, password)));
    }

    protected MockHttpSession sessionOf(String serviceNumber) throws Exception {
        MockHttpSession session = (MockHttpSession) login(serviceNumber, PASSWORD)
            .andExpect(status().isOk())
            .andReturn().getRequest().getSession(false);
        assertThat(session).isNotNull();
        return session;
    }

    /**
     * Tarayıcıdaki SPA gibi: XSRF-TOKEN çerezi + aynı değerde X-XSRF-TOKEN başlığı ile istek.
     * spring-security-test'in csrf() yardımcısı bilerek kullanılmaz: paylaşılan context'teki token deposunu
     * değiştirip gerçek çerez akışını test eden AuthIT'i bozuyor.
     */
    protected ResultActions send(MockHttpSession session, MockHttpServletRequestBuilder request, String json)
            throws Exception {
        Cookie xsrf = mockMvc.perform(get("/api/health").session(session))
            .andReturn().getResponse().getCookie("XSRF-TOKEN");
        assertThat(xsrf).isNotNull();
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mockMvc.perform(request.session(session).cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue()));
    }

    protected long idOf(ResultActions result) throws Exception {
        String body = result.andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).get("id").asLong();
    }
}
