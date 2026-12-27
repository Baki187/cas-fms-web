package com.casfms.aigen.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import java.util.Date;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.transaction.support.TransactionSynchronizationManager;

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
    @DisplayName("Transaction aktifken oturum hemen, commit'ten önce açılan yeni oturum commit'ten sonra kapanır")
    void terminateAll_whenTransactionIsActive_shouldExpireSessionsNowAndAfterCommit() {
        SessionInformation existing = new SessionInformation("12345", "onceki", new Date());
        SessionInformation openedBeforeCommit = new SessionInformation("12345", "arada-acilan", new Date());
        // İlk sorguda yalnızca eski oturum, commit sonrasındaki sorguda arada açılan oturum görünür
        when(sessionRegistry.getAllSessions("12345", false))
            .thenReturn(List.of(existing), List.of(openedBeforeCommit));

        TransactionSynchronizationManager.initSynchronization();
        try {
            sessionService.terminateAll("12345");

            assertThat(existing.isExpired()).isTrue();
            assertThat(openedBeforeCommit.isExpired()).isFalse();

            for (var synch : TransactionSynchronizationManager.getSynchronizations()) {
                synch.afterCommit();
            }

            assertThat(openedBeforeCommit.isExpired()).isTrue();
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }
}
