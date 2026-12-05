package com.accident.system.realtime;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

@Component // Spring creates this object for us
public class PublicSocketHandler extends TextWebSocketHandler {

    // Holds every open connection; safe when many users connect at once
    private final Set<WebSocketSession> sessions = ConcurrentHashMap.newKeySet();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        sessions.add(session);
    }

    // TEMPORARY test: remove later so strangers can't send to everyone
    @Override
    protected void handleTextMessage(WebSocketSession sender, TextMessage message) throws Exception {
        for (WebSocketSession session : sessions) {
            if (session.isOpen()) {
                session.sendMessage(message);
            }
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        // Forget closed tabs so we don't send to them
        sessions.remove(session);
    }
}