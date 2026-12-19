package com.accident.system.report;

import com.accident.system.entity.User;
import com.accident.system.enums.Role;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;
import java.util.List;
import java.util.Map;

@RestController
public class ReportController {

    private final ReportService service;

    public ReportController(ReportService service) {
        this.service = service;
    }

    @PostMapping("/api/accidents")
    public ResponseEntity<?> create(
            @AuthenticationPrincipal User citizen,
            @Valid @RequestBody CreateAccidentRequest request) {

        if (citizen == null || citizen.getId() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Please sign in"));
        }

        if (citizen.getRole() != Role.CITIZEN) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", "Only citizens can report accidents"));
        }

        var saved = service.saveReport(citizen.getId(), request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("id", saved.getId()));
    }

    @PostMapping("/api/accidents/{id}/confirm")
    public ResponseEntity<?> confirm(@PathVariable Long id, @AuthenticationPrincipal User citizen) {
        if (citizen == null || citizen.getId() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Please sign in"));
        }
        if (citizen.getRole() != Role.CITIZEN) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", "Only citizens can confirm accidents"));
        }

        int count = service.confirm(id, citizen.getId());
        return ResponseEntity.ok(Map.of("confirmationCount", count));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<?> reportError(ResponseStatusException error) {
        String message = error.getReason() == null ? "Request failed" : error.getReason();
        return ResponseEntity.status(error.getStatusCode()).body(Map.of("message", message));
    }

    @GetMapping("/api/accidents/active")
    public List<PublicAccident> active() {

        return service.activeReports();
    }

    @GetMapping("/api/accidents/mine")
    public ResponseEntity<?> mine(
            @AuthenticationPrincipal User citizen) {

        if (citizen == null || citizen.getId() == null) {

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Please sign in"));
        }

        if (citizen.getRole() != Role.CITIZEN) {

            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of(
                            "message",
                            "Only citizens can view their reports"));
        }

        return ResponseEntity.ok(
                service.myReports(citizen.getId()));
    }
}