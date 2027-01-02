package com.accident.system.dispatch;

import org.springframework.stereotype.Component;

import com.accident.system.realtime.AlertService;

// Passes need_update and status_update messages to the public map WebSocket.
@Component
public class RealPublicAlertSender implements PublicAlertSender {

    private final AlertService alertService;

    public RealPublicAlertSender(AlertService alertService) {
        this.alertService = alertService;
    }

    @Override
    public void send(Object payload) {
        alertService.alertPublic(payload);
    }
}