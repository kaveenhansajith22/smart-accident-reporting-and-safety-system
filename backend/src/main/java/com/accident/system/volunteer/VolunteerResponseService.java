package com.accident.system.volunteer;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Map;

import com.accident.system.dispatch.DistanceUtil;
import com.accident.system.entity.Accident;
import com.accident.system.entity.AccidentVolunteer;
import com.accident.system.entity.VolunteerProfile;
import com.accident.system.enums.AccidentStatus;
import com.accident.system.enums.VolunteerResponseStatus;
import com.accident.system.enums.VolunteerStatus;
import com.accident.system.firstaid.FirstAidService;
import com.accident.system.realtime.AlertService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class VolunteerResponseService implements VolunteerAlertService {

    private static final double RADIUS_KM = 1.5;
    private static final int LOCATION_MAX_AGE_MINUTES = 5;
    private static final int MAX_VOLUNTEERS = 3;

    private final VolunteerRepository volunteers;
    private final VolunteerAccidentRepository accidents;
    private final ResponderRepository responders;
    private final AlertService alertService;
    private final FirstAidService firstAidService;

    public VolunteerResponseService(VolunteerRepository volunteers,
            VolunteerAccidentRepository accidents,
            ResponderRepository responders,
            AlertService alertService,
            FirstAidService firstAidService) {
        this.volunteers = volunteers;
        this.accidents = accidents;
        this.responders = responders;
        this.alertService = alertService;
        this.firstAidService = firstAidService;
    }

    @Override
    public int alertNearby(Accident accident, Long reporterUserId) {
        LocalDateTime oldest = LocalDateTime.now(ZoneOffset.UTC).minusMinutes(LOCATION_MAX_AGE_MINUTES);
        int alerted = 0;

        for (VolunteerProfile volunteer : volunteers.findAll()) {
            boolean ready = volunteer.getStatus() == VolunteerStatus.APPROVED
                    && volunteer.isAvailable()
                    && !volunteer.getUserId().equals(reporterUserId)
                    && volunteer.getLocationUpdatedAt() != null
                    && volunteer.getLocationUpdatedAt().isAfter(oldest);
            if (!ready) {
                continue;
            }

            double km = DistanceUtil.distanceKm(accident.getLatitude(), accident.getLongitude(),
                    volunteer.getLatitude(), volunteer.getLongitude());
            if (km <= RADIUS_KM) {
                alertService.alertVolunteer(volunteer.getId(), Map.of(
                        "event", "volunteer_request",
                        "id", accident.getId(),
                        "type", accident.getType(),
                        "severity", accident.getSeverity(),
                        "latitude", accident.getLatitude(),
                        "longitude", accident.getLongitude(),
                        "distanceMeters", Math.round(km * 1000)));
                alerted++;
            }
        }
        return alerted;
    }

    // synchronized: two people pressing Accept together cannot both take the last
    // place
    public synchronized Map<String, Object> accept(Long userId, Long accidentId) {
        VolunteerProfile volunteer = approvedProfile(userId);
        Accident accident = accidents.findById(accidentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Accident not found"));

        if (accident.getStatus() == AccidentStatus.RESOLVED
                || accident.getStatus() == AccidentStatus.FALSE_ALARM) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This accident is closed");
        }
        if (responders.findByAccidentIdAndVolunteerId(accidentId, volunteer.getId()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You already accepted");
        }
        if (countResponders(accidentId) >= MAX_VOLUNTEERS) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Enough volunteers are already going");
        }

        AccidentVolunteer response = new AccidentVolunteer();
        response.setAccidentId(accidentId);
        response.setVolunteerId(volunteer.getId());
        response.setCreatedAt(LocalDateTime.now(ZoneOffset.UTC));
        responders.save(response);

        // the public map gets a count only, never names
        alertService.alertPublic(Map.of(
                "event", "volunteer_update", "id", accidentId, "volunteers", countResponders(accidentId)));

        return Map.of(
                "latitude", accident.getLatitude(),
                "longitude", accident.getLongitude(),
                "firstAid", firstAidService.get(accident.getType(), accident.getSeverity()));
    }

    public void arrived(Long userId, Long accidentId) {
        VolunteerProfile volunteer = approvedProfile(userId);
        AccidentVolunteer response = responders
                .findByAccidentIdAndVolunteerId(accidentId, volunteer.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Accept the accident first"));
        response.setStatus(VolunteerResponseStatus.ARRIVED);
        responders.save(response);
    }

    private long countResponders(Long accidentId) {
        return responders.countByAccidentIdAndStatusNot(accidentId, VolunteerResponseStatus.WITHDRAWN);
    }

    private VolunteerProfile approvedProfile(Long userId) {
        return volunteers.findByUserId(userId)
                .filter(p -> p.getStatus() == VolunteerStatus.APPROVED)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "Only approved volunteers can do this"));
    }
}