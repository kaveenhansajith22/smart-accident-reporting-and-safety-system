package com.accident.system.realtime;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import com.accident.system.enums.Role;
import com.accident.system.security.JwtService;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriComponentsBuilder;

@Component
public class ServiceSocketHandler extends TextWebSocketHandler {

    private final JwtService jwtService;

    // serviceId -> its open connections (one service may have several tabs)
    private final Map<Long, Set<WebSocketSession>> sessions = new ConcurrentHashMap<>();

    public ServiceSocketHandler(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws IOException {
        String token = UriComponentsBuilder.fromUri(session.getUri())
                .build().getQueryParams().getFirst("token");
        var user = jwtService.validate(token);

        // only a logged in SERVICE user may stay connected
        if (user.isEmpty() || user.get().role() != Role.SERVICE || user.get().serviceId() == null) {
            session.close(CloseStatus.POLICY_VIOLATION);
            return;
        }

        Long serviceId = user.get().serviceId();
        session.getAttributes().put("serviceId", serviceId);
        sessions.computeIfAbsent(serviceId, id -> ConcurrentHashMap.newKeySet()).add(session);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Long serviceId = (Long) session.getAttributes().get("serviceId");
        if (serviceId != null) {
            sessions.getOrDefault(serviceId, Set.of()).remove(session);
        }
    }

    public boolean isOnline(Long serviceId) {
        return sessions.getOrDefault(serviceId, Set.of()).stream().anyMatch(WebSocketSession::isOpen);
    }

    public void sendTo(Long serviceId, String json) {
        for (WebSocketSession session : sessions.getOrDefault(serviceId, Set.of())) {
            synchronized (session) {
                try {
                    if (session.isOpen()) {
                        session.sendMessage(new TextMessage(json));
                    }
                } catch (IOException e) {
                    sessions.get(serviceId).remove(session);
                }
            }
        }
    }
}
