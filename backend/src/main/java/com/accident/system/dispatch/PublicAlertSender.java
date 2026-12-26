package com.accident.system.dispatch;

// Stand-in for D's AlertService.alertPublic until it exists.
public interface PublicAlertSender {

    void send(Object payload);
}