package com.accident.system.volunteer;

import com.accident.system.entity.Accident;

public interface VolunteerAlertService {
    // returns how many volunteers were alerted
    int alertNearby(Accident accident, Long reporterUserId);
}