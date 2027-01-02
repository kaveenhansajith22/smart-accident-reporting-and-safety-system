package com.accident.system.report;

import com.accident.system.enums.ServiceType;
import com.accident.system.firstaid.FirstAidGuide;
import java.util.Map;

public record CreateAccidentResponse(
        Long id, Map<ServiceType, Integer> servicesAlerted, FirstAidGuide firstAid) {
}
