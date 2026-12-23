package com.accident.system.dispatch;

import org.springframework.stereotype.Component;

// Temporary: only prints. Delete when D's real AlertService is connected.
@Component
public class ConsoleServiceAlertSender implements ServiceAlertSender {

    @Override
    public void alert(Long serviceId, Object payload) {
        System.out.println("ALERT to service " + serviceId + ": " + payload);
    }
}