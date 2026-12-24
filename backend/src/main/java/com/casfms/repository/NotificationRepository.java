package com.casfms.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.casfms.domain.Notification;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    long countByRecipientIdAndReadFalse(Long recipientId);

    long countByRecipientServiceNumberAndReadFalse(String serviceNumber);

    /** Kullanıcının bildirimlerinden bir sayfa (REQ-NOTIF-02). */
    Page<Notification> findByRecipientServiceNumber(String serviceNumber, Pageable pageable);

    Page<Notification> findByRecipientServiceNumberAndRead(String serviceNumber, boolean read, Pageable pageable);

    /** Kullanıcının okunmamış bildirimlerinin hepsini okundu yapar; değişen satır sayısını döner. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE Notification n SET n.read = true WHERE n.recipient.id = :recipientId AND n.read = false")
    int markAllRead(@Param("recipientId") Long recipientId);
}
