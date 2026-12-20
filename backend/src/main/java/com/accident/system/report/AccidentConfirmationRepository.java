package com.accident.system.report;

import com.accident.system.entity.AccidentConfirmation;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccidentConfirmationRepository extends JpaRepository<AccidentConfirmation, Long> {

    boolean existsByAccidentIdAndUserId(Long accidentId, Long userId);
}
