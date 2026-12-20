package com.accident.system.admin;

import com.accident.system.entity.EmergencyService;
import com.accident.system.entity.User;
import com.accident.system.entity.VolunteerProfile;
import com.accident.system.enums.Role;
import com.accident.system.enums.ServiceType;
import com.accident.system.enums.VolunteerStatus;
import com.accident.system.repository.EmergencyServiceRepository;
import com.accident.system.repository.UserRepository;
import com.accident.system.repository.VolunteerProfileRepository;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminService {

    // ----- Data going in and out (records are short classes that only carry data) -----

    public record CreateServiceRequest(
            @NotBlank(message = "Service name is required") String name,
            @NotBlank(message = "Email is required") @Email(message = "Email is not valid") String email,
            @NotBlank(message = "Phone is required")
            @Pattern(regexp = "^[0-9+ ]{9,15}$", message = "Phone must be 9 to 15 digits") String phone,
            @NotBlank(message = "Password is required")
            @Size(min = 6, max = 72, message = "Password must be 6 to 72 characters") String password,
            @NotNull(message = "Service type is required") ServiceType type,
            @NotNull(message = "Latitude is required")
            @DecimalMin(value = "-90.0", message = "Latitude must be between -90 and 90")
            @DecimalMax(value = "90.0", message = "Latitude must be between -90 and 90") Double latitude,
            @NotNull(message = "Longitude is required")
            @DecimalMin(value = "-180.0", message = "Longitude must be between -180 and 180")
            @DecimalMax(value = "180.0", message = "Longitude must be between -180 and 180") Double longitude) { }

    public record CreatedService(Long serviceId, Long userId, String name, ServiceType type) { }

    // The profile plus the applicant's contact details, so the admin can decide
    public record PendingVolunteer(Long id, Long userId, String name, String email, String phone,
                                   String qualification, String certificateNo) { }

    public record ReviewResult(Long id, VolunteerStatus status) { }

    // ----- Dependencies -----

    private final UserRepository userRepository;
    private final EmergencyServiceRepository serviceRepository;
    private final VolunteerProfileRepository volunteerRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminService(UserRepository userRepository,
                        EmergencyServiceRepository serviceRepository,
                        VolunteerProfileRepository volunteerRepository,
                        PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.serviceRepository = serviceRepository;
        this.volunteerRepository = volunteerRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // ----- Create a service account -----

    // @Transactional: the user and the service are saved together. If the second save fails,
    // the first one is undone, so we never get a login without a service unit.
    @Transactional
    public CreatedService createService(CreateServiceRequest request) {
        String email = request.email().trim().toLowerCase();

        if (userRepository.findByEmail(email).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered");
        }

        User user = new User();
        user.setName(request.name().trim());
        user.setEmail(email);
        user.setPhone(request.phone().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.SERVICE);
        User savedUser = userRepository.save(user);

        EmergencyService service = new EmergencyService();
        service.setUserId(savedUser.getId());
        service.setName(request.name().trim());
        service.setType(request.type());
        service.setPhone(request.phone().trim());
        service.setLatitude(request.latitude());
        service.setLongitude(request.longitude());
        service.setAvailable(true);
        EmergencyService savedService = serviceRepository.save(service);

        return new CreatedService(savedService.getId(), savedUser.getId(), savedService.getName(), savedService.getType());
    }

    // ----- Volunteer applications -----

    public List<PendingVolunteer> pendingVolunteers() {
        List<VolunteerProfile> profiles = volunteerRepository.findByStatus(VolunteerStatus.PENDING);

        // Load all the applicants in one go and look them up by id
        List<Long> userIds = new ArrayList<>();
        for (VolunteerProfile profile : profiles) {
            userIds.add(profile.getUserId());
        }
        Map<Long, User> usersById = new HashMap<>();
        for (User user : userRepository.findAllById(userIds)) {
            usersById.put(user.getId(), user);
        }

        List<PendingVolunteer> result = new ArrayList<>();
        for (VolunteerProfile profile : profiles) {
            User user = usersById.get(profile.getUserId());
            result.add(new PendingVolunteer(
                    profile.getId(),
                    profile.getUserId(),
                    user == null ? null : user.getName(),
                    user == null ? null : user.getEmail(),
                    user == null ? null : user.getPhone(),
                    profile.getQualification(),
                    profile.getCertificateNo()));
        }
        return result;
    }

    @Transactional
    public ReviewResult reviewVolunteer(Long profileId, boolean approve) {
        VolunteerProfile profile = volunteerRepository.findById(profileId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Volunteer application not found"));

        // Only a waiting application can be decided, so an old decision cannot be changed by accident
        if (profile.getStatus() != VolunteerStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This application was already reviewed");
        }

        profile.setStatus(approve ? VolunteerStatus.APPROVED : VolunteerStatus.REJECTED);
        volunteerRepository.save(profile);
        return new ReviewResult(profile.getId(), profile.getStatus());
    }
}