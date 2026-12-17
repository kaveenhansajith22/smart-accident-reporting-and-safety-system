package com.accident.system.dispatch;

import static com.accident.system.enums.AccidentType.COLLISION;
import static com.accident.system.enums.AccidentType.FIRE;
import static com.accident.system.enums.AccidentType.PEDESTRIAN;
import static com.accident.system.enums.AccidentType.ROLLOVER;
import static com.accident.system.enums.ServiceType.AMBULANCE;
import static com.accident.system.enums.ServiceType.POLICE;
import static com.accident.system.enums.Severity.CRITICAL;
import static com.accident.system.enums.Severity.MINOR;
import static com.accident.system.enums.Severity.SERIOUS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.EnumSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.accident.system.enums.AccidentType;
import com.accident.system.enums.ServiceType;
import com.accident.system.enums.Severity;

class DispatchRulesTest {

    @Test
    void minorCollisionWithNoInjuryNeedsOnlyPolice() {
        Set<ServiceType> result = DispatchRules.neededServices(COLLISION, MINOR, false);
        assertEquals(EnumSet.of(POLICE), result);
    }

    @Test
    void injuredPersonNeedsAmbulanceEvenIfMinor() {
        Set<ServiceType> result = DispatchRules.neededServices(COLLISION, MINOR, true);
        assertEquals(EnumSet.of(AMBULANCE, POLICE), result);
    }

    @Test
    void seriousPedestrianAccidentNeedsAmbulanceAndPolice() {
        Set<ServiceType> result = DispatchRules.neededServices(PEDESTRIAN, SERIOUS, false);
        assertEquals(EnumSet.of(AMBULANCE, POLICE), result);
    }

    @Test
    void minorFireNeedsOnlyFireService() {
        Set<ServiceType> result = DispatchRules.neededServices(FIRE, MINOR, false);
        assertEquals(EnumSet.of(ServiceType.FIRE), result);
    }

    @Test
    void criticalFireNeedsAllThree() {
        // CRITICAL adds ambulance and police even though the type is only FIRE.
        Set<ServiceType> result = DispatchRules.neededServices(FIRE, CRITICAL, false);
        assertEquals(EnumSet.allOf(ServiceType.class), result);
    }

    @Test
    void injuredRolloverNeedsAllThree() {
        Set<ServiceType> result = DispatchRules.neededServices(ROLLOVER, MINOR, true);
        assertEquals(EnumSet.allOf(ServiceType.class), result);
    }

    @Test
    void everyCombinationAssignsAtLeastOneService() {
        // Tries all types x severities x injured values.
        for (AccidentType type : AccidentType.values()) {
            for (Severity severity : Severity.values()) {
                for (boolean injured : new boolean[] {true, false}) {
                    Set<ServiceType> result =
                            DispatchRules.neededServices(type, severity, injured);
                    assertFalse(result.isEmpty(),
                            "Nobody assigned for " + type + " " + severity + " " + injured);
                }
            }
        }
    }
}