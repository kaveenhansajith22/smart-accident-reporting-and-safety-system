package com.accident.system.report;

import com.accident.system.enums.AccidentStatus;
import com.accident.system.enums.AccidentType;
import com.accident.system.enums.Severity;

import java.time.LocalDateTime;

public record MyReport(
        Long id,
        AccidentType type,
        Severity severity,
        AccidentStatus status,
        LocalDateTime createdAt,
        LocalDateTime resolvedAt) {
}