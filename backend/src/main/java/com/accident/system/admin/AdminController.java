package com.accident.system.admin;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Every URL here starts with /api/admin, which SecurityConfig allows for ADMIN only
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @PostMapping("/services")
    public ResponseEntity<AdminService.CreatedService> createService(
            @Valid @RequestBody AdminService.CreateServiceRequest request) {
        return ResponseEntity.status(201).body(adminService.createService(request));
    }

    @GetMapping("/volunteers/pending")
    public List<AdminService.PendingVolunteer> pendingVolunteers() {
        return adminService.pendingVolunteers();
    }

    @PatchMapping("/volunteers/{id}/review")
    public AdminService.ReviewResult review(@PathVariable Long id, @RequestParam boolean approve) {
        return adminService.reviewVolunteer(id, approve);
    }
}