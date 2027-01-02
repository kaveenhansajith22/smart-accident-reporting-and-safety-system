package com.accident.system.realtime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

// Simulated SMS: a real SMS gateway would replace only the send method
@Component
public class SmsSender {

    private static final Logger log = LoggerFactory.getLogger(SmsSender.class);

    public void send(String phone, String message) {
        log.info("SIMULATED SMS to {}: {}", phone, message);
    }
}