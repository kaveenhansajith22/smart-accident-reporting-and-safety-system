package com.accident.system.realtime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

@Service
public class AlertServiceImpl implements AlertService {

    private static final Logger log = LoggerFactory.getLogger(AlertServiceImpl.class);

    private final PublicSocketHandler publicSocket;
    private final ObjectMapper objectMapper;

    public AlertServiceImpl(PublicSocketHandler publicSocket, ObjectMapper objectMapper) {
        this.publicSocket = publicSocket;
        this.objectMapper = objectMapper;
    }

    @Override
    public void alertPublic(Object payload) {
        // browsers understand JSON text, not Java objects
        publicSocket.sendToAll(objectMapper.writeValueAsString(payload));
    }

    // The methods below are still temporary: private sockets come in task 2
    @Override
    public void alertService(Long serviceId, Object payload) {
        log.info("STUB alert to service {}: {}", serviceId, payload);
    }

    @Override
    public void alertVolunteer(Long volunteerId, Object payload) {
        log.info("STUB alert to volunteer {}: {}", volunteerId, payload);
    }

    @Override
    public boolean isServiceOnline(Long serviceId) {
        return false;
    }
}