package com.accident.system.dispatch;

import java.time.LocalDateTime;

import com.accident.system.enums.AccidentType;
import com.accident.system.enums.NeedStatus;
import com.accident.system.enums.ServiceType;
import com.accident.system.enums.Severity;

// What a service sees about one case. No reporter id or name, ever.
public record ServiceCaseView(Long accidentId,
                              ServiceType serviceNeeded,
                              NeedStatus status,
                              AccidentType type,
                              Severity severity,
                              boolean injured,
                              String description,
                              double latitude,
                              double longitude,
                              double distanceKm,
                              LocalDateTime acceptedAt,
                              LocalDateTime doneAt) {
}
