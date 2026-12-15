package com.casfms.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.casfms.domain.Notification;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    long countByRecipientIdAndReadFalse(Long recipientId);
}
