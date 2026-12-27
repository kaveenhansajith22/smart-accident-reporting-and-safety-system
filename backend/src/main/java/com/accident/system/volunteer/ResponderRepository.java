package com.accident.system.volunteer;

import java.util.Optional;

import com.accident.system.entity.AccidentVolunteer;
import com.accident.system.enums.VolunteerResponseStatus;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ResponderRepository extends JpaRepository<AccidentVolunteer, Long> {
    Optional<AccidentVolunteer> findByAccidentIdAndVolunteerId(Long accidentId, Long volunteerId);

    long countByAccidentIdAndStatusNot(Long accidentId, VolunteerResponseStatus status);
}