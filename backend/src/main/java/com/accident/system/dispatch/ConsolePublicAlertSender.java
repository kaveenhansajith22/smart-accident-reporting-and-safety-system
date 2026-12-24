package com.accident.system.dispatch;

import org.springframework.stereotype.Component;

// Temporary: only prints. Delete when D's real AlertService is connected.
@Component
public class ConsolePublicAlertSender implements PublicAlertSender {

    @Override
    public void send(Object payload) {
        System.out.println("PUBLIC message: " + payload);
    }
}
