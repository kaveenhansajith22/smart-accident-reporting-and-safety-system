package com.accident.system.report;

import com.accident.system.security.CurrentUser;
import com.accident.system.volunteer.VolunteerAlertService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
public class ReportController {

    private final ReportService service;
    private final AccidentPhotoService photos;

    private final CurrentUser currentUser;

    private final VolunteerAlertService volunteerAlerts;

    public ReportController(ReportService service, AccidentPhotoService photos, CurrentUser currentUser,
            VolunteerAlertService volunteerAlerts) {
        this.volunteerAlerts = volunteerAlerts;
        this.currentUser = currentUser;
        this.photos = photos;
        this.service = service;
    }

    @PostMapping("/api/accidents")
    public ResponseEntity<?> create(
            @RequestParam(defaultValue = "false") boolean reportAnyway,
            @Valid @RequestBody CreateAccidentRequest request) {

        Long citizenId = currentUser.userId();
        if (!reportAnyway) {
            var warning = service.findPossibleDuplicate(citizenId, request);
            if (warning.isPresent()) {
                return ResponseEntity.status(HttpStatus.CONFLICT).body(warning.get());
            }
        }

        var saved = service.saveReport(citizenId, request);
        volunteerAlerts.alertNearby(saved, citizenId);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("id", saved.getId()));
    }

    @PostMapping(value = "/api/accidents/{id}/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, String> uploadPhoto(@PathVariable Long id,
            @RequestParam(value = "photo", required = false) MultipartFile photo) {
        String url = photos.upload(id, currentUser.userId(), photo);
        return Map.of("photoUrl", url);
    }

    @GetMapping("/api/accidents/{id}/photo")
    public ResponseEntity<byte[]> viewPhoto(@PathVariable Long id) {
        AccidentPhoto photo = photos.load(id, currentUser.userId());
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType(photo.getContentType()))
                .body(photo.getData());
    }

    @PostMapping("/api/accidents/{id}/confirm")
    public ResponseEntity<?> confirm(@PathVariable Long id) {
        int count = service.confirm(id, currentUser.userId());
        return ResponseEntity.ok(Map.of("confirmationCount", count));
    }

    @GetMapping("/api/accidents/active")
    public List<PublicAccident> active() {

        return service.activeReports();
    }

    @GetMapping("/api/accidents/mine")
    public List<MyReport> mine() {
        return service.myReports(currentUser.userId());
    }
}