package com.accident.system.repository;

import com.accident.system.entity.VolunteerProfile;
import com.accident.system.enums.VolunteerStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VolunteerProfileRepository extends JpaRepository<VolunteerProfile, Long> {

    // The admin's list of applications that are waiting for a decision
    List<VolunteerProfile> findByStatus(VolunteerStatus status);
}