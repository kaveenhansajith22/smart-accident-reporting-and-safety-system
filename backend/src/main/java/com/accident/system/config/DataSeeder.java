package com.accident.system.config;

import com.accident.system.entity.EmergencyService;
import com.accident.system.entity.User;
import com.accident.system.entity.VolunteerProfile;
import com.accident.system.enums.Role;
import com.accident.system.enums.ServiceType;
import com.accident.system.enums.VolunteerStatus;
import com.accident.system.repository.EmergencyServiceRepository;
import com.accident.system.repository.UserRepository;
import com.accident.system.repository.VolunteerProfileRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Component
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final EmergencyServiceRepository serviceRepository;
    private final VolunteerProfileRepository volunteerRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(UserRepository userRepository,
                      EmergencyServiceRepository serviceRepository,
                      VolunteerProfileRepository volunteerRepository,
                      PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.serviceRepository = serviceRepository;
        this.volunteerRepository = volunteerRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        // Only seed an empty database, so restarting never creates duplicates
        if (userRepository.count() > 0) {
            return;
        }

        createUser("Demo Admin", "admin@demo.com", "0710000001", "admin123", Role.ADMIN);
        createUser("Demo Citizen", "citizen@demo.com", "0710000002", "citizen123", Role.CITIZEN);

        // Test coordinates around Negombo (the area used in our design)
        createService("Negombo Ambulance", "ambulance@demo.com", "0711000001", ServiceType.AMBULANCE, 7.2100, 79.8400);
        createService("Negombo Police", "police@demo.com", "0711000002", ServiceType.POLICE, 7.2050, 79.8350);
        createService("Negombo Fire Brigade", "fire@demo.com", "0711000003", ServiceType.FIRE, 7.2150, 79.8450);

        // A volunteer is a CITIZEN with an APPROVED profile (not a separate role)
        User volunteer = createUser("Demo Volunteer", "volunteer@demo.com", "0710000003", "volunteer123", Role.CITIZEN);
        VolunteerProfile profile = new VolunteerProfile();
        profile.setUserId(volunteer.getId());
        profile.setQualification("First aid certificate");
        profile.setCertificateNo("DEMO-001");
        profile.setStatus(VolunteerStatus.APPROVED);
        profile.setAvailable(true);
        profile.setLatitude(7.2090);
        profile.setLongitude(79.8380);
        profile.setLocationUpdatedAt(LocalDateTime.now(ZoneOffset.UTC));
        volunteerRepository.save(profile);

        // A second citizen whose volunteer application is still waiting for the admin
        User applicant = createUser("Demo Applicant", "applicant@demo.com", "0710000004", "applicant123", Role.CITIZEN);
        VolunteerProfile pending = new VolunteerProfile();
        pending.setUserId(applicant.getId());
        pending.setQualification("St John first aid course");
        pending.setCertificateNo("DEMO-002");
        pending.setStatus(VolunteerStatus.PENDING);
        volunteerRepository.save(pending);

        System.out.println("DataSeeder: demo data created.");
    }

    private User createUser(String name, String email, String phone, String password, Role role) {
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        user.setPhone(phone);
        user.setPasswordHash(passwordEncoder.encode(password));   // hash, never store the plain text
        user.setRole(role);
        return userRepository.save(user);
    }

    private void createService(String name, String email, String phone,
                               ServiceType type, double lat, double lng) {
        User user = createUser(name, email, phone, "service123", Role.SERVICE);
        EmergencyService service = new EmergencyService();
        service.setUserId(user.getId());
        service.setName(name);
        service.setType(type);
        service.setPhone(phone);
        service.setLatitude(lat);
        service.setLongitude(lng);
        service.setAvailable(true);
        serviceRepository.save(service);
    }
}