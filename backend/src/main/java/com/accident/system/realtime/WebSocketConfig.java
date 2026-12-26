package com.accident.system.realtime;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration // Spring reads this class for settings at startup
@EnableWebSocket // switches WebSocket support on
public class WebSocketConfig implements WebSocketConfigurer {

    private final PublicSocketHandler publicHandler;
    private final ServiceSocketHandler serviceHandler;
    private final VolunteerSocketHandler volunteerHandler;

    // Spring passes the handlers in, so we don't create them ourselves
    public WebSocketConfig(PublicSocketHandler publicHandler,
            ServiceSocketHandler serviceHandler,
            VolunteerSocketHandler volunteerHandler) {
        this.publicHandler = publicHandler;
        this.serviceHandler = serviceHandler;
        this.volunteerHandler = volunteerHandler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(publicHandler, "/ws/public");
        registry.addHandler(serviceHandler, "/ws/service");
        registry.addHandler(volunteerHandler, "/ws/volunteer");
    }
}