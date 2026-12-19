package com.accident.system.security;

import com.accident.system.entity.EmergencyService;
import com.accident.system.entity.User;
import com.accident.system.enums.Role;
import com.accident.system.repository.EmergencyServiceRepository;
import com.accident.system.repository.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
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

    public record RegisterRequest(
            @NotBlank(message = "Name is required") String name,
            @NotBlank(message = "Email is required") @Email(message = "Email is not valid") String email,
            @NotBlank(message = "Phone is required")
            @Pattern(regexp = "^[0-9+ ]{9,15}$", message = "Phone must be 9 to 15 digits") String phone,
            @NotBlank(message = "Password is required")
            @Size(min = 6, max = 72, message = "Password must be 6 to 72 characters") String password) { }

    public record RegisterResponse(Long id) { }

    public record MeResponse(Long userId, Role role, Long serviceId) { }

    private final UserRepository userRepository;
    private final EmergencyServiceRepository serviceRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final CurrentUser currentUser;

    public AuthController(UserRepository userRepository,
                          EmergencyServiceRepository serviceRepository,
                          PasswordEncoder passwordEncoder,
                          JwtService jwtService,
                          CurrentUser currentUser) {
        this.userRepository = userRepository;
        this.serviceRepository = serviceRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.currentUser = currentUser;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest request) {
        String email = request.email().trim().toLowerCase();

        if (userRepository.findByEmail(email).isPresent()) {
            return ResponseEntity.status(409).body(Map.of("message", "Email is already registered"));
        }

        User user = new User();
        user.setName(request.name().trim());
        user.setEmail(email);
        user.setPhone(request.phone().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.CITIZEN);   // always CITIZEN, never taken from the request

        User saved = userRepository.save(user);
        return ResponseEntity.status(201).body(new RegisterResponse(saved.getId()));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        Optional<User> found = userRepository.findByEmail(request.email().trim().toLowerCase());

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

        String token = jwtService.createToken(user, serviceId);
        return ResponseEntity.ok(new LoginResponse(token, user.getRole(), user.getName(), user.getId(), serviceId));
    }

    // Who am I? Needs a valid token (the security rules answer 401 without one)
    @GetMapping("/me")
    public MeResponse me() {
        return new MeResponse(currentUser.userId(), currentUser.role(), currentUser.serviceId());
    }
}