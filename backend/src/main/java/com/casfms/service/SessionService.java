package com.casfms.service;

import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.casfms.domain.Role;
import com.casfms.domain.User;
import com.casfms.repository.UserRepository;

import lombok.RequiredArgsConstructor;

/**
 * Açık oturumların kaydı ve sonlandırılması (REQ-USER-02, REQ-USER-03, REQ-USER-06, REQ-SYS-02).
 * Oturumlar SessionRegistry'de sicil numarasıyla tutulur. Sonlandırılan oturumun bir sonraki isteği 401 alır.
 */
@Service
@RequiredArgsConstructor
public class SessionService {

    private final SessionRegistry sessionRegistry;
    private final UserRepository userRepository;

    /** Girişten sonra çağrılır; kaydedilmeyen oturum sonradan sonlandırılamaz. */
    public void register(String sessionId, String serviceNumber) {
        sessionRegistry.registerNewSession(sessionId, serviceNumber);
    }

    /** Kullanıcının tüm açık oturumlarını sonlandırır. */
    public void terminateAll(String serviceNumber) {
        nowAndAfterCommit(() -> expire(Set.of(serviceNumber)));
    }

    /** Kullanıcının verilen oturum dışındaki tüm açık oturumlarını sonlandırır (REQ-USER-06). */
    public void terminateOthers(String serviceNumber, String currentSessionId) {
        nowAndAfterCommit(() -> sessionRegistry.getAllSessions(serviceNumber, false).stream()
            .filter(session -> !session.getSessionId().equals(currentSessionId))
            .forEach(SessionInformation::expireNow));
    }

    /** SUPER_ADMIN dışındaki herkesin oturumlarını sonlandırır. */
    public void terminateAllExceptSuperAdmins() {
        Set<String> superAdmins = userRepository.findByRoleInOrderByServiceNumber(Set.of(Role.SUPER_ADMIN)).stream()
            .map(User::getServiceNumber)
            .collect(Collectors.toSet());
        nowAndAfterCommit(() -> expire(sessionRegistry.getAllPrincipals().stream()
            .filter(principal -> !superAdmins.contains(principal))
            .toList()));
    }

    private void expire(Collection<?> principals) {
        for (Object principal : principals) {
            sessionRegistry.getAllSessions(principal, false).forEach(SessionInformation::expireNow);
        }
    }

    /** Commit'ten sonra tekrarlanır: arada, henüz görünmeyen değişiklikten önceki duruma göre giriş yapılmış olabilir. */
    private void nowAndAfterCommit(Runnable action) {
        action.run();
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        }
    }
}
