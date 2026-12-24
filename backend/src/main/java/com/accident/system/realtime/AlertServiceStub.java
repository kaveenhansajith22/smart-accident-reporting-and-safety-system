package com.accident.system.realtime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

// Temporary: lets teammates call AlertService before real sending is built
@Service
public class AlertServiceStub implements AlertService {

    private static final Logger log = LoggerFactory.getLogger(AlertServiceStub.class);

    @Override
    public void alertService(Long serviceId, Object payload) {
        log.info("STUB alert to service {}: {}", serviceId, payload);
    }

    @Override
    public void alertPublic(Object payload) {
        log.info("STUB public alert: {}", payload);
    }

    @Override
    public void alertVolunteer(Long volunteerId, Object payload) {
        log.info("STUB alert to volunteer {}: {}", volunteerId, payload);
    }

    @Override
    public boolean isServiceOnline(Long serviceId) {
        return false; // nobody is tracked as online yet
    }
}