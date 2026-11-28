package com.accident.system.repository;

import com.accident.system.entity.EmergencyService;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmergencyServiceRepository extends JpaRepository<EmergencyService, Long> {
}