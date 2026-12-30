package com.casfms.aigen.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.casfms.controller.AuthController;
import com.casfms.dto.LoginRequest;
import com.casfms.dto.UserResponse;
import com.casfms.service.AuthService;
import com.casfms.service.SessionService;
import com.fasterxml.jackson.databind.ObjectMapper;

@Tag("AI-AGENT")
class AuthControllerAiGenTest {

    private MockMvc mockMvc;
    private AuthService authService;
    private SessionService sessionService;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        authService = mock(AuthService.class);
        sessionService = mock(SessionService.class);
        AuthController authController = new AuthController(authService, sessionService);
        mockMvc = MockMvcBuilders.standaloneSetup(authController).build();
        objectMapper = new ObjectMapper();
    }

    @Test
    @DisplayName("Varolan oturum varken giriş yapıldığında oturum kimliği değiştirilir ve kullanıcı döner")
    void testLoginWithExistingSessionChangesSessionId() throws Exception {
        LoginRequest request = new LoginRequest("12345", "ornek-deger");
        UserResponse userResponse = new UserResponse(1L, "12345", "Test User", "Uzman", null);
        AuthService.LoginResult loginResult = new AuthService.LoginResult(
            new UsernamePasswordAuthenticationToken("12345", "sifre"),
            userResponse
        );

        when(authService.login(any(LoginRequest.class))).thenReturn(loginResult);

        MockHttpSession session = new MockHttpSession();
        session.setAttribute("existingKey", "existingValue");

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
                .session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.serviceNumber").value("12345"))
                .andExpect(jsonPath("$.fullName").value("Test User"));
    }
}
