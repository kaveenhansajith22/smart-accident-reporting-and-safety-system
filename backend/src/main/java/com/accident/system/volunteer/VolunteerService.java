package com.accident.system.volunteer;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

import com.accident.system.entity.VolunteerProfile;
import com.accident.system.enums.VolunteerStatus;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class VolunteerService {

    private final VolunteerRepository volunteers;

    public VolunteerService(VolunteerRepository volunteers) {
        this.volunteers = volunteers;
    }

    public VolunteerProfile apply(Long userId, String qualification, String certificateNo) {
        if (volunteers.findByUserId(userId).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You have already applied");
        }
        VolunteerProfile profile = new VolunteerProfile();
        profile.setUserId(userId);
        profile.setQualification(qualification);
        profile.setCertificateNo(certificateNo);
        profile.setStatus(VolunteerStatus.PENDING); // an admin must approve first
        return volunteers.save(profile);
    }

    public void setAvailability(Long userId, boolean available) {
        VolunteerProfile profile = approvedProfile(userId);
        profile.setAvailable(available);
        volunteers.save(profile);
    }

    public void updateLocation(Long userId, double latitude, double longitude) {
        VolunteerProfile profile = approvedProfile(userId);
        profile.setLatitude(latitude);
        profile.setLongitude(longitude);
        // the time lets us ignore old locations later
        profile.setLocationUpdatedAt(LocalDateTime.now(ZoneOffset.UTC));
        volunteers.save(profile);
    }

    private VolunteerProfile approvedProfile(Long userId) {
        return volunteers.findByUserId(userId)
                .filter(p -> p.getStatus() == VolunteerStatus.APPROVED)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "Only approved volunteers can do this"));
    }
}