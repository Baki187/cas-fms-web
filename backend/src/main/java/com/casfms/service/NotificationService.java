package com.casfms.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casfms.domain.Mission;
import com.casfms.domain.Notification;
import com.casfms.domain.User;
import com.casfms.dto.NotificationResponse;
import com.casfms.dto.UnreadCountResponse;
import com.casfms.exception.ForbiddenException;
import com.casfms.exception.NotFoundException;
import com.casfms.repository.NotificationRepository;
import com.casfms.repository.UserRepository;

import lombok.RequiredArgsConstructor;

/** Bildirimler (REQ-NOTIF-01). Her kullanıcı yalnızca kendi bildirimlerini görür ve değiştirir. */
@Service
@RequiredArgsConstructor
@Transactional
public class NotificationService {

    static final String NOT_FOUND = "Bildirim bulunamadı";
    static final String FORBIDDEN = "Bu bildirime erişim yetkiniz yok";

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    /** Akış servislerinin kullandığı bildirim oluşturma; çağıranın işlemine (transaction) katılır. */
    public void notify(User recipient, Mission mission, String message) {
        Notification notification = new Notification();
        notification.setRecipient(recipient);
        notification.setMission(mission);
        notification.setMessage(message);
        notificationRepository.save(notification);
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> list(String serviceNumber) {
        return notificationRepository.findByRecipientServiceNumberOrderByCreatedAtDescIdDesc(serviceNumber).stream()
            .map(NotificationResponse::from)
            .toList();
    }

    @Transactional(readOnly = true)
    public UnreadCountResponse unreadCount(String serviceNumber) {
        return new UnreadCountResponse(notificationRepository.countByRecipientServiceNumberAndReadFalse(serviceNumber));
    }

    /** Yoksa 404, başkasınınsa 403. Zaten okunmuşsa değişiklik yok (idempotent). */
    public NotificationResponse markRead(Long id, String serviceNumber) {
        Notification notification = notificationRepository.findById(id)
            .orElseThrow(() -> new NotFoundException(NOT_FOUND));
        if (!notification.getRecipient().getServiceNumber().equals(serviceNumber)) {
            throw new ForbiddenException(FORBIDDEN);
        }
        notification.setRead(true);
        return NotificationResponse.from(notification);
    }

    /** Kendi okunmamış bildirimlerinin hepsini okundu yapar; yanıt yeni okunmamış sayısıdır (0). */
    public UnreadCountResponse markAllRead(String serviceNumber) {
        User user = userRepository.findByServiceNumber(serviceNumber)
            .orElseThrow(() -> new NotFoundException("Kullanıcı bulunamadı"));
        notificationRepository.markAllRead(user.getId());
        return new UnreadCountResponse(notificationRepository.countByRecipientIdAndReadFalse(user.getId()));
    }
}
