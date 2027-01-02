package com.accident.system.dispatch;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import com.accident.system.realtime.AlertService;

// Passes our alerts to D's AlertService (WebSocket, with SMS fallback if offline).
@Component
public class RealServiceAlertSender implements ServiceAlertSender {

    private final AlertService alertService;

    private final ApplicationEventPublisher events;

    public RealServiceAlertSender(AlertService alertService, ApplicationEventPublisher events) {
        this.events = events;
        this.alertService = alertService;
    }

    @Override
    public void alert(Long serviceId, Object payload) {
        events.publishEvent(new ServiceAlert(serviceId, payload));
    }

    @Override
    public boolean isOnline(Long serviceId) {
        return alertService.isServiceOnline(serviceId);
    }

    record ServiceAlert(Long serviceId, Object payload) {}

    // The dashboard can query the new case immediately after receiving this message.
    @TransactionalEventListener(fallbackExecution = true)
    public void deliver(ServiceAlert alert) {
        alertService.alertService(alert.serviceId(), alert.payload());
    }
}
