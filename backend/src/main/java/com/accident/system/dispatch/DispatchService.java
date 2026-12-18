package com.accident.system.dispatch;

import java.util.Map;

import com.accident.system.entity.Accident;
import com.accident.system.enums.ServiceType;

/**
 * Agreed with the team in section 9 of the brief. Do not change the methods
 * without asking the group chat first, because B and A call them.
 */
public interface DispatchService {

    // Creates one ServiceNeed per needed type and alerts the nearest services.
    // Returns how many services were alerted for each type.
    Map<ServiceType, Integer> dispatch(Accident accident);

    // Widens the search radius for needs that are still WAITING.
    void escalate(Long accidentId);
}
