package com.casfms.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.casfms.repository.UserRepository;

/** Gerçek SessionRegistryImpl kullanılır: çağrı sayısı değil, oturumun kapanıp kapanmadığı doğrulanır. */
@Tag("REQ-USER-02")
@Tag("REQ-USER-03")
class SessionServiceTest {

    private static final String PILOT = "300001";
    private static final String OTHER_PILOT = "300002";

    private final SessionRegistry sessionRegistry = new SessionRegistryImpl();
    private final SessionService service = new SessionService(sessionRegistry, mock(UserRepository.class));

    @AfterEach
    void clearTransaction() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    @DisplayName("REQ-USER-02, REQ-USER-03: Transaction yokken kullanıcının tüm oturumları hemen kapanır, başkasınınki açık kalır")
    void sessionsAreClosedImmediatelyWithoutTransaction() {
        service.register("telefon", PILOT);
        service.register("bilgisayar", PILOT);
        service.register("baska-kullanici", OTHER_PILOT);

        service.terminateAll(PILOT);

        assertThat(isClosed("telefon")).isTrue();
        assertThat(isClosed("bilgisayar")).isTrue();
        assertThat(isClosed("baska-kullanici")).isFalse();
    }

    @Test
    @DisplayName("REQ-USER-02, REQ-USER-03: Transaction içinde oturum hemen kapanır; commit'ten önce açılan yeni oturum commit'ten sonra kapanır")
    void sessionOpenedBeforeCommitIsClosedAfterCommit() {
        TransactionSynchronizationManager.initSynchronization();
        service.register("onceki", PILOT);

        service.terminateAll(PILOT);
        assertThat(isClosed("onceki")).as("Commit beklenmeden kapanmalı").isTrue();

        // Değişiklik henüz commit edilmedi: kullanıcı eski rolü / durumuyla yeniden giriş yapabilir
        service.register("arada-acilan", PILOT);
        assertThat(isClosed("arada-acilan")).as("Commit'ten önce açık").isFalse();

        TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
        assertThat(isClosed("arada-acilan")).as("Commit'ten sonra kapanmalı").isTrue();
    }

    private boolean isClosed(String sessionId) {
        return sessionRegistry.getSessionInformation(sessionId).isExpired();
    }
}
