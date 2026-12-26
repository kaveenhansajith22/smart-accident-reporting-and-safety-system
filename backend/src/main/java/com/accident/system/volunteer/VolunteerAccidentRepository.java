package com.accident.system.volunteer;

import com.accident.system.entity.Accident;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VolunteerAccidentRepository extends JpaRepository<Accident, Long> {
}