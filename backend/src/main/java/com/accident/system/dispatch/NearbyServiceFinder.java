package com.accident.system.dispatch;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.accident.system.entity.EmergencyService;
import com.accident.system.enums.ServiceType;
import com.accident.system.repository.EmergencyServiceRepository;

/**
 * Finds the nearest available services of one type for an accident location.
 */
@Component
public class NearbyServiceFinder {

    // Widen the search only when nobody is found in the smaller circle.
    private static final double[] RADII_KM = {10.0, 25.0, 50.0};

    // Alerting everyone would be noisy, so we only alert the closest few.
    private static final int MAX_SERVICES = 3;

    /** A service together with its distance from the accident. */
    public record ServiceDistance(EmergencyService service, double distanceKm) {
    }

    private final EmergencyServiceRepository repository;

    // Spring passes the repository in here (dependency injection).
    public NearbyServiceFinder(EmergencyServiceRepository repository) {
        this.repository = repository;
    }

    public List<ServiceDistance> findNearest(ServiceType type, double latitude, double longitude) {
        // findAll() is simple for a demo. A query method in the repository
        // would be better for many services (future work).
        return selectNearest(repository.findAll(), type, latitude, longitude);
    }

    // Escalation: only 25 km and 50 km, and never services we already alerted.
    public List<ServiceDistance> findWider(ServiceType type, double latitude, double longitude,
                                           Set<Long> alreadyAlerted) {
        return selectWider(repository.findAll(), type, latitude, longitude, alreadyAlerted);
    }

    // Static and database-free, so a unit test can call it with a hand-made list.
    static List<ServiceDistance> selectNearest(List<EmergencyService> all,
                                               ServiceType type,
                                               double latitude,
                                               double longitude) {
        List<ServiceDistance> candidates = new ArrayList<>();
        for (EmergencyService service : all) {
            // A busy or offline unit must never be alerted.
            if (service.getType() == type && service.isAvailable()) {
                double km = DistanceUtil.distanceKm(latitude, longitude,
                        service.getLatitude(), service.getLongitude());
                candidates.add(new ServiceDistance(service, km));
            }
        }

        // Nearest first.
        candidates.sort(Comparator.comparingDouble(ServiceDistance::distanceKm));

        for (double radius : RADII_KM) {
            List<ServiceDistance> inside = new ArrayList<>();
            for (ServiceDistance candidate : candidates) {
                if (candidate.distanceKm() <= radius) {
                    inside.add(candidate);
                }
            }
            // Stop at the first radius that finds anybody.
            if (!inside.isEmpty()) {
                return inside.subList(0, Math.min(MAX_SERVICES, inside.size()));
            }
        }

        // Nobody within 50 km.
        return new ArrayList<>();
    }

    static List<ServiceDistance> selectWider(List<EmergencyService> all,
                                             ServiceType type,
                                             double latitude,
                                             double longitude,
                                             Set<Long> alreadyAlerted) {
        List<ServiceDistance> candidates = new ArrayList<>();
        for (EmergencyService service : all) {
            if (service.getType() == type && service.isAvailable()
                    && !alreadyAlerted.contains(service.getId())) {
                double km = DistanceUtil.distanceKm(latitude, longitude,
                        service.getLatitude(), service.getLongitude());
                candidates.add(new ServiceDistance(service, km));
            }
        }
        candidates.sort(Comparator.comparingDouble(ServiceDistance::distanceKm));

        for (double radius : new double[] {25.0, 50.0}) {
            List<ServiceDistance> inside = new ArrayList<>();
            for (ServiceDistance candidate : candidates) {
                if (candidate.distanceKm() <= radius) {
                    inside.add(candidate);
                }
            }
            if (!inside.isEmpty()) {
                return inside.subList(0, Math.min(MAX_SERVICES, inside.size()));
            }
        }
        return new ArrayList<>();
    }
}