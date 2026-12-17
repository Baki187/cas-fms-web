package com.casfms.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.casfms.domain.Notification;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    long countByRecipientIdAndReadFalse(Long recipientId);

    long countByRecipientServiceNumberAndReadFalse(String serviceNumber);

    /** Kullanıcının bildirimleri, yeniden eskiye (REQ-NOTIF-01). */
    List<Notification> findByRecipientServiceNumberOrderByCreatedAtDescIdDesc(String serviceNumber);

    /** Kullanıcının okunmamış bildirimlerinin hepsini okundu yapar; değişen satır sayısını döner. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE Notification n SET n.read = true WHERE n.recipient.id = :recipientId AND n.read = false")
    int markAllRead(@Param("recipientId") Long recipientId);
}
