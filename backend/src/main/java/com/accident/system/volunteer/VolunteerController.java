package com.accident.system.volunteer;

import java.util.Map;

import com.accident.system.entity.VolunteerProfile;
import com.accident.system.security.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/volunteers")
public class VolunteerController {

    private final VolunteerService volunteerService;
    private final CurrentUser currentUser;

    public VolunteerController(VolunteerService volunteerService, CurrentUser currentUser) {
        this.volunteerService = volunteerService;
        this.currentUser = currentUser;
    }

    // the shape of the JSON we accept, with its rules
    public record ApplyRequest(
            @NotBlank(message = "Qualification is required") String qualification,
            @NotBlank(message = "Certificate number is required") String certificateNo) {
    }

    public record LocationRequest(
            @NotNull @DecimalMin("-90") @DecimalMax("90") Double latitude,
            @NotNull @DecimalMin("-180") @DecimalMax("180") Double longitude) {
    }

    @PostMapping("/apply")
    public Map<String, Object> apply(@Valid @RequestBody ApplyRequest request) {
        VolunteerProfile profile = volunteerService.apply(
                currentUser.userId(), request.qualification(), request.certificateNo());
        return Map.of("id", profile.getId(), "status", profile.getStatus());
    }

    @PatchMapping("/availability")
    public Map<String, Boolean> availability(@RequestParam boolean available) {
        volunteerService.setAvailability(currentUser.userId(), available);
        return Map.of("available", available);
    }

    @PatchMapping("/location")
    public Map<String, String> location(@Valid @RequestBody LocationRequest request) {
        volunteerService.updateLocation(currentUser.userId(), request.latitude(), request.longitude());
        return Map.of("message", "Location saved");
    }
}