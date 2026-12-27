package com.accident.system.volunteer;

import java.util.Optional;

import com.accident.system.entity.VolunteerProfile;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VolunteerRepository extends JpaRepository<VolunteerProfile, Long> {
    Optional<VolunteerProfile> findByUserId(Long userId);
}