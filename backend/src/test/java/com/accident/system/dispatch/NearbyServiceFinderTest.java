package com.accident.system.dispatch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.accident.system.dispatch.NearbyServiceFinder.ServiceDistance;
import com.accident.system.entity.EmergencyService;
import com.accident.system.enums.ServiceType;

class NearbyServiceFinderTest {

    // Accident location. 0.01 degree of latitude is about 1.11 km.
    private static final double LAT = 6.9344;
    private static final double LON = 79.8428;

    // Helper: builds a service that is "degreesNorth" north of the accident.
    private EmergencyService service(long id, ServiceType type,
                                     double degreesNorth, boolean available) {
        EmergencyService s = new EmergencyService();
        s.setId(id);
        s.setType(type);
        s.setLatitude(LAT + degreesNorth);
        s.setLongitude(LON);
        s.setAvailable(available);
        return s;
    }

    @Test
    void returnsNearestThreeInOrder() {
        List<EmergencyService> all = List.of(
                service(4, ServiceType.AMBULANCE, 0.04, true),
                service(1, ServiceType.AMBULANCE, 0.01, true),
                service(3, ServiceType.AMBULANCE, 0.03, true),
                service(2, ServiceType.AMBULANCE, 0.02, true));

        List<ServiceDistance> result =
                NearbyServiceFinder.selectNearest(all, ServiceType.AMBULANCE, LAT, LON);

        assertEquals(3, result.size());
        assertEquals(1L, result.get(0).service().getId());
        assertEquals(2L, result.get(1).service().getId());
        assertEquals(3L, result.get(2).service().getId());
    }

    @Test
    void skipsUnavailableServices() {
        List<EmergencyService> all = List.of(
                service(1, ServiceType.AMBULANCE, 0.01, false),
                service(2, ServiceType.AMBULANCE, 0.02, true));

        List<ServiceDistance> result =
                NearbyServiceFinder.selectNearest(all, ServiceType.AMBULANCE, LAT, LON);

        assertEquals(1, result.size());
        assertEquals(2L, result.get(0).service().getId());
    }

    @Test
    void skipsOtherServiceTypes() {
        List<EmergencyService> all = List.of(
                service(1, ServiceType.POLICE, 0.01, true));

        List<ServiceDistance> result =
                NearbyServiceFinder.selectNearest(all, ServiceType.AMBULANCE, LAT, LON);

        assertTrue(result.isEmpty());
    }

    @Test
    void widensToTwentyFiveKmWhenNobodyIsWithinTenKm() {
        // 0.2 degree is about 22 km: outside 10 km, inside 25 km.
        List<EmergencyService> all = List.of(
                service(1, ServiceType.AMBULANCE, 0.2, true));

        List<ServiceDistance> result =
                NearbyServiceFinder.selectNearest(all, ServiceType.AMBULANCE, LAT, LON);

        assertEquals(1, result.size());
    }

    @Test
    void doesNotWidenWhenSomeoneIsAlreadyWithinTenKm() {
        // One service at about 5.5 km and one at about 22 km.
        List<EmergencyService> all = List.of(
                service(1, ServiceType.AMBULANCE, 0.05, true),
                service(2, ServiceType.AMBULANCE, 0.2, true));

        List<ServiceDistance> result =
                NearbyServiceFinder.selectNearest(all, ServiceType.AMBULANCE, LAT, LON);

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).service().getId());
    }

    @Test
    void returnsNothingWhenEveryoneIsBeyondFiftyKm() {
        // 0.6 degree is about 67 km.
        List<EmergencyService> all = List.of(
                service(1, ServiceType.AMBULANCE, 0.6, true));

        List<ServiceDistance> result =
                NearbyServiceFinder.selectNearest(all, ServiceType.AMBULANCE, LAT, LON);

        assertTrue(result.isEmpty());
    }

        @Test
    void widerSearchSkipsServicesAlreadyAlerted() {
        List<EmergencyService> all = List.of(
                service(1, ServiceType.AMBULANCE, 0.2, true),
                service(2, ServiceType.AMBULANCE, 0.21, true));

        List<ServiceDistance> result = NearbyServiceFinder.selectWider(
                all, ServiceType.AMBULANCE, LAT, LON, Set.of(1L));

        assertEquals(1, result.size());
        assertEquals(2L, result.get(0).service().getId());
    }

    @Test
    void widerSearchReachesFiftyKm() {
        // 0.4 degree is about 44 km.
        List<EmergencyService> all = List.of(service(1, ServiceType.AMBULANCE, 0.4, true));

        assertEquals(1, NearbyServiceFinder.selectWider(
                all, ServiceType.AMBULANCE, LAT, LON, Set.of()).size());
    }
}
