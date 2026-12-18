package com.accident.system.security;

import com.accident.system.entity.User;
import com.accident.system.enums.Role;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;

// Creates and checks JWTs. A JWT is three Base64 parts joined by dots:  header.payload.signature
// The signature is an HMAC of the first two parts made with our secret, so nobody can change
// the payload (for example CITIZEN -> ADMIN) without the signature failing.
@Service
public class JwtService {

    // What we read back from a valid token
    public record TokenData(Long userId, Role role, Long serviceId) { }

    private static final String ALGORITHM = "HmacSHA256";

    private final JsonMapper jsonMapper;
    private final byte[] secret;
    private final long expiryMinutes;

    public JwtService(JsonMapper jsonMapper,
                      @Value("${app.jwt.secret:}") String configuredSecret,
                      @Value("${app.jwt.expiry-minutes:120}") long expiryMinutes) {
        this.jsonMapper = jsonMapper;
        this.expiryMinutes = expiryMinutes;

        if (configuredSecret.isBlank()) {
            // No secret configured: make a random one. Fine for development, but every restart
            // invalidates old tokens. Set app.jwt.secret in application-local.properties to keep them.
            byte[] random = new byte[32];
            new SecureRandom().nextBytes(random);
            this.secret = random;
            System.out.println("WARNING: app.jwt.secret is not set, using a random secret for this run.");
        } else if (configuredSecret.length() < 32) {
            throw new IllegalStateException("app.jwt.secret must be at least 32 characters");
        } else {
            this.secret = configuredSecret.getBytes(StandardCharsets.UTF_8);
        }
    }

    // serviceId is only given for SERVICE users (null otherwise)
    public String createToken(User user, Long serviceId) {
        long now = Instant.now().getEpochSecond();
        long expiresAt = now + expiryMinutes * 60;

        // Only numbers and enum names go in here, so building the JSON as text is safe
        String header = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
        String payload = "{\"sub\":\"" + user.getId() + "\""
                + ",\"role\":\"" + user.getRole().name() + "\""
                + (serviceId != null ? ",\"serviceId\":" + serviceId : "")
                + ",\"iat\":" + now
                + ",\"exp\":" + expiresAt + "}";

        String unsigned = encode(header) + "." + encode(payload);
        return unsigned + "." + sign(unsigned);
    }

    // Returns the data if the token is genuine and not expired, otherwise empty
    @SuppressWarnings("unchecked")
    public Optional<TokenData> validate(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3) {
                return Optional.empty();
            }

            // Recompute the signature and compare. isEqual takes the same time however many
            // characters match, so an attacker cannot learn the signature bit by bit.
            String expected = sign(parts[0] + "." + parts[1]);
            if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                                       parts[2].getBytes(StandardCharsets.UTF_8))) {
                return Optional.empty();
            }

            byte[] payloadBytes = Base64.getUrlDecoder().decode(parts[1]);
            Map<String, Object> claims = jsonMapper.readValue(payloadBytes, Map.class);

            long expiresAt = ((Number) claims.get("exp")).longValue();
            if (Instant.now().getEpochSecond() >= expiresAt) {
                return Optional.empty();   // expired
            }

            Long userId = Long.valueOf((String) claims.get("sub"));
            Role role = Role.valueOf((String) claims.get("role"));
            Long serviceId = claims.get("serviceId") == null ? null : ((Number) claims.get("serviceId")).longValue();
            return Optional.of(new TokenData(userId, role, serviceId));

        } catch (Exception e) {
            return Optional.empty();   // anything unreadable counts as an invalid token
        }
    }

    private String sign(String data) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(secret, ALGORITHM));
            byte[] signature = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(signature);
        } catch (Exception e) {
            throw new IllegalStateException("Could not sign token", e);
        }
    }

    private String encode(String text) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }
}