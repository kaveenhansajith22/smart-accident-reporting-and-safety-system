package com.accident.system.dispatch;

import org.springframework.data.jpa.repository.JpaRepository;

import com.accident.system.entity.Notification;

import java.util.List;

// Stores the log of which service was alerted about which accident.
public interface NotificationRepository extends JpaRepository<Notification, Long> {

        // Which alerts were already sent for this accident? Used to avoid alerting twice.
    List<Notification> findByAccidentId(Long accidentId);
}