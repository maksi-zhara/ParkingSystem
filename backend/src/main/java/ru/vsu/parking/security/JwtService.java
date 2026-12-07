package ru.vsu.parking.security;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import ru.vsu.parking.config.properties.JwtProperties;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
public class JwtService {

    private static final String HMAC_SHA256 = "HmacSHA256";
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private final ObjectMapper objectMapper;
    private final String secret;
    private final long accessTokenTtlMinutes;
    private final Clock clock;

    @Autowired
    public JwtService(JwtProperties jwtProperties) {
        this(
                new ObjectMapper(),
                jwtProperties.secret(),
                jwtProperties.accessTokenTtlMinutes(),
                Clock.systemUTC()
        );
    }

    JwtService(ObjectMapper objectMapper, String secret, long accessTokenTtlMinutes, Clock clock) {
        this.objectMapper = objectMapper;
        this.secret = secret;
        this.accessTokenTtlMinutes = accessTokenTtlMinutes;
        this.clock = clock;
    }

    public String generateToken(UserPrincipal userPrincipal) {
        Instant now = Instant.now(clock);
        Instant expiresAt = now.plus(accessTokenTtlMinutes, ChronoUnit.MINUTES);

        Map<String, Object> header = new LinkedHashMap<>();
        header.put("alg", "HS256");
        header.put("typ", "JWT");

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sub", userPrincipal.getEmail());
        payload.put("userId", userPrincipal.getId().toString());
        payload.put("fullName", userPrincipal.getFullName());
        payload.put("roles", userPrincipal.getRoleCodes());
        payload.put("iat", now.getEpochSecond());
        payload.put("exp", expiresAt.getEpochSecond());

        String encodedHeader = encodeJson(header);
        String encodedPayload = encodeJson(payload);
        String unsignedToken = encodedHeader + "." + encodedPayload;

        return unsignedToken + "." + sign(unsignedToken);
    }

    public Optional<JwtUserClaims> parseToken(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3) {
                return Optional.empty();
            }

            String unsignedToken = parts[0] + "." + parts[1];
            String expectedSignature = sign(unsignedToken);
            if (!constantTimeEquals(expectedSignature, parts[2])) {
                return Optional.empty();
            }

            Map<String, Object> payload = objectMapper.readValue(decode(parts[1]), MAP_TYPE);
            if (isExpired(payload)) {
                return Optional.empty();
            }

            String email = (String) payload.get("sub");
            String userId = (String) payload.get("userId");
            String fullName = (String) payload.get("fullName");
            List<String> roles = readRoles(payload.get("roles"));

            if (email == null || userId == null || fullName == null) {
                return Optional.empty();
            }

            return Optional.of(new JwtUserClaims(UUID.fromString(userId), email, fullName, roles));
        } catch (Exception exception) {
            log.debug("JWT parsing failed", exception);
            return Optional.empty();
        }
    }

    private boolean isExpired(Map<String, Object> payload) {
        Object expiresAt = payload.get("exp");
        if (!(expiresAt instanceof Number number)) {
            return true;
        }

        return Instant.now(clock).getEpochSecond() >= number.longValue();
    }

    private List<String> readRoles(Object roles) {
        if (!(roles instanceof List<?> roleList)) {
            return List.of();
        }

        return roleList.stream()
                .filter(String.class::isInstance)
                .map(String.class::cast)
                .toList();
    }

    private String encodeJson(Map<String, Object> value) {
        try {
            return encode(objectMapper.writeValueAsBytes(value));
        } catch (Exception exception) {
            throw new IllegalStateException("Cannot encode JWT JSON", exception);
        }
    }

    private String sign(String value) {
        try {
            Mac mac = Mac.getInstance(HMAC_SHA256);
            SecretKeySpec key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_SHA256);
            mac.init(key);
            return encode(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("Cannot sign JWT", exception);
        }
    }

    private String encode(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private byte[] decode(String value) {
        return Base64.getUrlDecoder().decode(value);
    }

    private boolean constantTimeEquals(String left, String right) {
        return MessageDigestHolder.equals(
                left.getBytes(StandardCharsets.UTF_8),
                right.getBytes(StandardCharsets.UTF_8)
        );
    }

    private static class MessageDigestHolder {
        private static boolean equals(byte[] left, byte[] right) {
            return java.security.MessageDigest.isEqual(left, right);
        }
    }
}
