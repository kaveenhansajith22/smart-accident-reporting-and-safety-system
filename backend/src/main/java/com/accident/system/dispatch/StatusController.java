package com.accident.system.dispatch;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.accident.system.enums.NeedStatus;
import com.accident.system.security.CurrentUser;

@RestController
public class StatusController {

    private final StatusService statusService;
    private final CurrentUser currentUser;

    public StatusController(StatusService statusService, CurrentUser currentUser) {
        this.statusService = statusService;
        this.currentUser = currentUser;
    }

    // A's SecurityConfig already limits this URL to role SERVICE.
    @PatchMapping("/api/accidents/{id}/status")
    public ResponseEntity<Map<String, String>> updateStatus(@PathVariable Long id,
                                                            @RequestParam NeedStatus status) {
        StatusService.Result result = statusService.update(id, currentUser.serviceId(), status);
        return switch (result) {
            case UPDATED -> ResponseEntity.ok(Map.of("message", "Status updated to " + status));
            case NOT_YOURS -> ResponseEntity.status(403)
                    .body(Map.of("message", "Only the service that accepted this case can update it"));
            case BAD_STEP -> ResponseEntity.status(409)
                    .body(Map.of("message", "Wrong order. Use ON_THE_WAY, then ARRIVED, then DONE"));
        };
    }
}