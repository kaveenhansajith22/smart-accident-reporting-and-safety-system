package com.accident.system.repository;

import com.accident.system.entity.EmergencyService;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EmergencyServiceRepository extends JpaRepository<EmergencyService, Long> {

    // Finds the service unit that belongs to a SERVICE user (used by login to return serviceId)
    Optional<EmergencyService> findByUserId(Long userId);
}