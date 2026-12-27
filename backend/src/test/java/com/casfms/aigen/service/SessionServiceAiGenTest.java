package com.casfms.aigen.service;

import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.casfms.domain.Role;
import com.casfms.domain.User;
import com.casfms.repository.UserRepository;
import com.casfms.service.SessionService;

@Tag("AI-AGENT")
class SessionServiceAiGenTest {

    @Mock
    private SessionRegistry sessionRegistry;

    @Mock
    private UserRepository userRepository;

    private SessionService sessionService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        sessionService = new SessionService(sessionRegistry, userRepository);
    }

    @Test
    @DisplayName("İşlem sırasında transaksiyon aktifken afterCommit senaryosunu tetikler")
    void terminateAll_whenTransactionSynchronizationIsActive_shouldRegisterSynchronization() {
        // Satır 66'daki dalın (isSynchronizationActive() == true) ve 70-71'in (afterCommit callback) kaplanması
        TransactionSynchronizationManager.initSynchronization();
        try {
            when(sessionRegistry.getAllPrincipals()).thenReturn(List.of("12345"));
            when(sessionRegistry.getAllSessions("12345", false)).thenReturn(List.of());

            sessionService.terminateAll("12345");

            // Transaction senkronizasyonu tetiklendiğinde afterCommit çalıştırılmalı
            for (var synch : TransactionSynchronizationManager.getSynchronizations()) {
                synch.afterCommit();
            }

            verify(sessionRegistry, atLeast(2)).getAllSessions("12345", false);
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }
}
