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
    private final VolunteerSocketHandler volunteerSocket;
    private final ObjectMapper objectMapper;

    public AlertServiceImpl(PublicSocketHandler publicSocket,
            ServiceSocketHandler serviceSocket,
            VolunteerSocketHandler volunteerSocket,
            ObjectMapper objectMapper) {
        this.publicSocket = publicSocket;
        this.serviceSocket = serviceSocket;
        this.volunteerSocket = volunteerSocket;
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

    @Override
    public void alertVolunteer(Long volunteerId, Object payload) {
        volunteerSocket.sendTo(volunteerId, objectMapper.writeValueAsString(payload));
    }

    @Override
    public boolean isServiceOnline(Long serviceId) {
        return serviceSocket.isOnline(serviceId);
    }
}