package com.accident.system.security;

import com.accident.system.entity.EmergencyService;
import com.accident.system.entity.User;
import com.accident.system.enums.Role;
import com.accident.system.repository.EmergencyServiceRepository;
import com.accident.system.repository.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    // Records are short classes that only carry data (the JSON going in and out)
    public record LoginRequest(String email, String password) { }
    public record LoginResponse(String token, Role role, String name, Long userId, Long serviceId) { }

    private final UserRepository userRepository;
    private final EmergencyServiceRepository serviceRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthController(UserRepository userRepository,
                          EmergencyServiceRepository serviceRepository,
                          PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.serviceRepository = serviceRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        Optional<User> found = userRepository.findByEmail(request.email());

        // Same message for "no such email" and "wrong password", so attackers cannot learn which emails exist
        if (found.isEmpty() || !passwordEncoder.matches(request.password(), found.get().getPasswordHash())) {
            return ResponseEntity.status(401).body(Map.of("message", "Wrong email or password"));
        }

        User user = found.get();

        Long serviceId = null;   // only SERVICE users have one
        if (user.getRole() == Role.SERVICE) {
            serviceId = serviceRepository.findByUserId(user.getId())
                    .map(EmergencyService::getId)
                    .orElse(null);
        }

        // STUB: a fake token. The real JWT replaces this in Stage 1.
        String fakeToken = "stub-token-" + user.getId();
        return ResponseEntity.ok(new LoginResponse(fakeToken, user.getRole(), user.getName(), user.getId(), serviceId));
    }
}