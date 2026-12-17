package com.accident.system.realtime;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration // Spring reads this class for settings at startup
@EnableWebSocket // switches WebSocket support on
public class WebSocketConfig implements WebSocketConfigurer {

    private final PublicSocketHandler publicHandler;

    // Spring passes the handler in, so we don't create it ourselves
    public WebSocketConfig(PublicSocketHandler publicHandler) {
        this.publicHandler = publicHandler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(publicHandler, "/ws/public");
    }
}