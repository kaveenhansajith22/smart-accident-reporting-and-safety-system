package com.accident.system.realtime;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import com.accident.system.enums.VolunteerStatus;
import com.accident.system.security.JwtService;
import com.accident.system.volunteer.VolunteerRepository;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriComponentsBuilder;

@Component
public class VolunteerSocketHandler extends TextWebSocketHandler {

    private final JwtService jwtService;
    private final VolunteerRepository volunteers;

    // volunteer profile id -> open connections
    private final Map<Long, Set<WebSocketSession>> sessions = new ConcurrentHashMap<>();

    public VolunteerSocketHandler(JwtService jwtService, VolunteerRepository volunteers) {
        this.jwtService = jwtService;
        this.volunteers = volunteers;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws IOException {
        String token = UriComponentsBuilder.fromUri(session.getUri())
                .build().getQueryParams().getFirst("token");

        // only a logged in user with an APPROVED volunteer profile may stay
        var profile = jwtService.validate(token)
                .flatMap(user -> volunteers.findByUserId(user.userId()))
                .filter(p -> p.getStatus() == VolunteerStatus.APPROVED);

        if (profile.isEmpty()) {
            session.close(CloseStatus.POLICY_VIOLATION);
            return;
        }

        Long volunteerId = profile.get().getId();
        session.getAttributes().put("volunteerId", volunteerId);
        sessions.computeIfAbsent(volunteerId, id -> ConcurrentHashMap.newKeySet()).add(session);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Long volunteerId = (Long) session.getAttributes().get("volunteerId");
        if (volunteerId != null) {
            sessions.getOrDefault(volunteerId, Set.of()).remove(session);
        }
    }

    public void sendTo(Long volunteerId, String json) {
        for (WebSocketSession session : sessions.getOrDefault(volunteerId, Set.of())) {
            synchronized (session) {
                try {
                    if (session.isOpen()) {
                        session.sendMessage(new TextMessage(json));
                    }
                } catch (IOException e) {
                    sessions.get(volunteerId).remove(session);
                }
            }
        }
    }
}