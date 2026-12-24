package com.accident.system.realtime;

public interface AlertService {
    void alertService(Long serviceId, Object payload);

    void alertPublic(Object payload);

    void alertVolunteer(Long volunteerId, Object payload);

    boolean isServiceOnline(Long serviceId);
}
