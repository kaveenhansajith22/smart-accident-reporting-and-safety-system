package com.accident.system.report;

import com.accident.system.enums.AccidentType;

// Only include details needed to decide whether this is the same accident.
public record DuplicateWarning(
        String message,
        Long accidentId,
        AccidentType type,
        long distanceMeters,
        boolean canConfirm) {
}
