package com.accident.system.realtime;

import com.accident.system.repository.EmergencyServiceRepository;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

@Service
public class AlertServiceImpl implements AlertService {

    private final PublicSocketHandler publicSocket;
    private final ServiceSocketHandler serviceSocket;
    private final VolunteerSocketHandler volunteerSocket;
    private final ObjectMapper objectMapper;
    private final SmsSender smsSender;
    private final EmergencyServiceRepository services;

    public AlertServiceImpl(PublicSocketHandler publicSocket,
            ServiceSocketHandler serviceSocket,
            VolunteerSocketHandler volunteerSocket,
            ObjectMapper objectMapper,
            SmsSender smsSender,
            EmergencyServiceRepository services) {
        this.publicSocket = publicSocket;
        this.serviceSocket = serviceSocket;
        this.volunteerSocket = volunteerSocket;
        this.objectMapper = objectMapper;
        this.smsSender = smsSender;
        this.services = services;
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
            // offline: send a simulated SMS to the service's phone instead
            services.findById(serviceId).ifPresent(
                    service -> smsSender.send(service.getPhone(), "New accident alert. Please open your dashboard."));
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