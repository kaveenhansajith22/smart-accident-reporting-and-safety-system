package com.accident.system.report;

import com.accident.system.entity.User;
import com.accident.system.enums.Role;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
public class ReportController {

    private final ReportService service;
    private final AccidentPhotoService photos;

    public ReportController(ReportService service, AccidentPhotoService photos) {
        this.photos = photos;
        this.service = service;
    }

    @PostMapping("/api/accidents")
    public ResponseEntity<?> create(
            @AuthenticationPrincipal User citizen,
            @RequestParam(defaultValue = "false") boolean reportAnyway,
            @Valid @RequestBody CreateAccidentRequest request) {

        if (citizen == null || citizen.getId() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Please sign in"));
        }

        if (citizen.getRole() != Role.CITIZEN) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", "Only citizens can report accidents"));
        }

        if (!reportAnyway) {
            var warning = service.findPossibleDuplicate(citizen.getId(), request);
            if (warning.isPresent()) {
                return ResponseEntity.status(HttpStatus.CONFLICT).body(warning.get());
            }
        }

        var saved = service.saveReport(citizen.getId(), request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("id", saved.getId()));
    }

    @PostMapping(value = "/api/accidents/{id}/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, String> uploadPhoto(@PathVariable Long id,
            @AuthenticationPrincipal User citizen,
            @RequestParam(value = "photo", required = false) MultipartFile photo) {
        String url = photos.upload(id, requireCitizenId(citizen), photo);
        return Map.of("photoUrl", url);
    }

    @GetMapping("/api/accidents/{id}/photo")
    public ResponseEntity<byte[]> viewPhoto(@PathVariable Long id, @AuthenticationPrincipal User citizen) {
        AccidentPhoto photo = photos.load(id, requireCitizenId(citizen));
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType(photo.getContentType()))
                .body(photo.getData());
    }

    private Long requireCitizenId(User citizen) {
        if (citizen == null || citizen.getId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please sign in");
        }
        if (citizen.getRole() != Role.CITIZEN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only citizens can access report photos");
        }
        return citizen.getId();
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

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<?> invalidInput() {
        return ResponseEntity.badRequest().body(Map.of("message", "Check the report fields and request format"));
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
