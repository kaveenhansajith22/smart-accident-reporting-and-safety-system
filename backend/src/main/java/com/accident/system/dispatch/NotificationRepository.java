package com.accident.system.dispatch;

import org.springframework.data.jpa.repository.JpaRepository;

import com.accident.system.entity.Notification;

// Stores the log of which service was alerted about which accident.
public interface NotificationRepository extends JpaRepository<Notification, Long> {
}