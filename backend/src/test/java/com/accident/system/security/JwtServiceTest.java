package com.accident.system.security;

import com.accident.system.entity.User;
import com.accident.system.enums.Role;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String SECRET = "a-test-secret-that-is-long-enough-123456";

    private JwtService service(String secret, long minutes) {
        return new JwtService(JsonMapper.builder().build(), secret, minutes);
    }

    private User user(Role role) {
        User user = new User();
        user.setId(5L);
        user.setRole(role);
        return user;
    }

    @Test
    void validTokenGivesBackTheSameData() {
        JwtService jwt = service(SECRET, 60);
        String token = jwt.createToken(user(Role.SERVICE), 9L);

        JwtService.TokenData data = jwt.validate(token).orElseThrow();
        assertEquals(5L, data.userId());
        assertEquals(Role.SERVICE, data.role());
        assertEquals(9L, data.serviceId());
    }

    @Test
    void changedPayloadIsRejected() {
        JwtService jwt = service(SECRET, 60);
        String[] parts = jwt.createToken(user(Role.CITIZEN), null).split("\\.");

        // swap the payload for a forged one that says ADMIN, keep the old signature
        String forged = java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(
                "{\"sub\":\"5\",\"role\":\"ADMIN\",\"exp\":9999999999}".getBytes());
        assertTrue(jwt.validate(parts[0] + "." + forged + "." + parts[2]).isEmpty());
    }

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        String token = service(SECRET, 60).createToken(user(Role.ADMIN), null);
        assertTrue(service("another-secret-that-is-also-long-enough-99", 60).validate(token).isEmpty());
    }

    @Test
    void expiredTokenIsRejected() {
        JwtService jwt = service(SECRET, 0);   // expires immediately
        assertTrue(jwt.validate(jwt.createToken(user(Role.CITIZEN), null)).isEmpty());
    }

    @Test
    void garbageIsRejected() {
        assertTrue(service(SECRET, 60).validate("not-a-token").isEmpty());
    }
}