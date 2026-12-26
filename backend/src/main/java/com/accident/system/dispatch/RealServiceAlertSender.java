package com.accident.system.dispatch;

import org.springframework.stereotype.Component;

import com.accident.system.realtime.AlertService;

// Passes our alerts to D's AlertService (WebSocket, with SMS fallback if offline).
@Component
public class RealServiceAlertSender implements ServiceAlertSender {

    private final AlertService alertService;

    public RealServiceAlertSender(AlertService alertService) {
        this.alertService = alertService;
    }

    @Override
    public void alert(Long serviceId, Object payload) {
        alertService.alertService(serviceId, payload);
    }
}
