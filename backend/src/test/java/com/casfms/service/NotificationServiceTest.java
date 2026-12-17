package com.casfms.service;

import static com.casfms.service.MissionFixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.casfms.domain.Notification;
import com.casfms.domain.Role;
import com.casfms.exception.ForbiddenException;
import com.casfms.exception.NotFoundException;
import com.casfms.repository.NotificationRepository;
import com.casfms.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
@Tag("REQ-NOTIF-01")
class NotificationServiceTest {

    @Mock private NotificationRepository notificationRepository;
    @Mock private UserRepository userRepository;
    @InjectMocks private NotificationService service;

    private Notification notificationOf(String recipientServiceNumber) {
        Notification n = new Notification();
        n.setId(1L);
        n.setRecipient(user(5L, recipientServiceNumber, Role.PILOT, true));
        n.setMessage("Yeni görev: Görev Alfa");
        return n;
    }

    @Test
    @DisplayName("REQ-NOTIF-01: Kendi bildirimi okundu yapılır")
    void markOwnRead() {
        Notification n = notificationOf("300001");
        when(notificationRepository.findById(1L)).thenReturn(Optional.of(n));

        assertThat(service.markRead(1L, "300001").read()).isTrue();
        assertThat(n.isRead()).isTrue();
    }

    @Test
    @DisplayName("REQ-NOTIF-01: Başkasının bildirimi → 403, değişmez")
    void markOthersReadIsForbidden() {
        Notification n = notificationOf("300001");
        when(notificationRepository.findById(1L)).thenReturn(Optional.of(n));

        assertThatThrownBy(() -> service.markRead(1L, "300002"))
            .isInstanceOf(ForbiddenException.class)
            .hasMessage("Bu bildirime erişim yetkiniz yok");
        assertThat(n.isRead()).isFalse();
    }

    @Test
    @DisplayName("REQ-NOTIF-01: Olmayan bildirim → 404")
    void markMissingIsNotFound() {
        when(notificationRepository.findById(1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.markRead(1L, "300001")).isInstanceOf(NotFoundException.class);
    }
}
