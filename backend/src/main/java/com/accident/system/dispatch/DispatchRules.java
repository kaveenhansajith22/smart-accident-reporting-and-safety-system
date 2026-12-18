package com.accident.system.dispatch;

import java.util.EnumSet;
import java.util.Set;

import com.accident.system.enums.AccidentType;
import com.accident.system.enums.ServiceType;
import com.accident.system.enums.Severity;

/**
 * Decides which service types are needed for an accident.
 * These rules are our team's assumptions, not official police or ambulance rules.
 */
public final class DispatchRules {

    // Utility class: only static methods, so nobody should create an object of it.
    private DispatchRules() {
    }

    public static Set<ServiceType> neededServices(AccidentType type,
                                                  Severity severity,
                                                  boolean injured) {
        // A Set cannot hold the same value twice, so no duplicates are possible.
        Set<ServiceType> needed = EnumSet.noneOf(ServiceType.class);

        boolean seriousOrWorse = severity == Severity.SERIOUS
                || severity == Severity.CRITICAL;

        if (injured || seriousOrWorse) {
            needed.add(ServiceType.AMBULANCE);
        }

        if (type == AccidentType.FIRE || type == AccidentType.ROLLOVER) {
            needed.add(ServiceType.FIRE);
        }

        if (type == AccidentType.COLLISION
                || type == AccidentType.PEDESTRIAN
                || type == AccidentType.ROLLOVER
                || type == AccidentType.MOTORCYCLE
                || severity == Severity.CRITICAL) {
            needed.add(ServiceType.POLICE);
        }

        // Safety net: never leave a report with nobody assigned.
        if (needed.isEmpty()) {
            needed.add(ServiceType.POLICE);
        }

        return needed;
    }
}