package com.accident.system.dispatch;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.accident.system.security.CurrentUser;

@RestController
public class AcceptController {

    private final AcceptService acceptService;
    private final CurrentUser currentUser;

    public AcceptController(AcceptService acceptService, CurrentUser currentUser) {
        this.acceptService = acceptService;
        this.currentUser = currentUser;
    }

    // A's SecurityConfig already limits this URL to role SERVICE.
    @PatchMapping("/api/accidents/{id}/accept")
    public ResponseEntity<Map<String, String>> accept(@PathVariable Long id) {
        boolean won = acceptService.accept(id, currentUser.serviceId());
        if (won) {
            return ResponseEntity.ok(Map.of("message", "You accepted this case"));
        }
        return ResponseEntity.status(409)
                .body(Map.of("message", "Already taken, or this service type is not needed"));
    }
}