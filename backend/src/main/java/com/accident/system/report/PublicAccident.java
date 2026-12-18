package com.accident.system.report;

import com.accident.system.enums.*;
import java.util.List;

public record PublicAccident(
        Long id,
        AccidentType type,
        Severity severity,
        double latitude,
        double longitude,
        AccidentStatus status,
        int confirmationCount,
        List<Need> needs,
        long volunteersResponding) {

    public record Need(
            ServiceType serviceType,
            NeedStatus status) {
    }
}