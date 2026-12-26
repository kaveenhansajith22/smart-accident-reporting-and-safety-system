package com.accident.system.realtime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

@Service
public class AlertServiceImpl implements AlertService {

    private static final Logger log = LoggerFactory.getLogger(AlertServiceImpl.class);

    private final PublicSocketHandler publicSocket;
    private final ServiceSocketHandler serviceSocket;
    private final ObjectMapper objectMapper;

    public AlertServiceImpl(PublicSocketHandler publicSocket,
            ServiceSocketHandler serviceSocket,
            ObjectMapper objectMapper) {
        this.publicSocket = publicSocket;
        this.serviceSocket = serviceSocket;
        this.objectMapper = objectMapper;
    }

    @Override
    public void alertPublic(Object payload) {
        // browsers understand JSON text, not Java objects
        publicSocket.sendToAll(objectMapper.writeValueAsString(payload));
    }

    @Override
    public void alertService(Long serviceId, Object payload) {
        if (isServiceOnline(serviceId)) {
            serviceSocket.sendTo(serviceId, objectMapper.writeValueAsString(payload));
        } else {
            // task 3 will send the simulated SMS here
            log.info("Service {} is offline, alert not sent: {}", serviceId, payload);
        }
    }

    // Still temporary: the volunteer socket comes next
    @Override
    public void alertVolunteer(Long volunteerId, Object payload) {
        log.info("STUB alert to volunteer {}: {}", volunteerId, payload);
    }

    @Override
    public boolean isServiceOnline(Long serviceId) {
        return serviceSocket.isOnline(serviceId);
    }
}