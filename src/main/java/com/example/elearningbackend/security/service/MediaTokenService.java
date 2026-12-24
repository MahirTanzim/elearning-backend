package com.example.elearningbackend.security.service;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * Creates and checks short-lived links of the form  lessonId.expiresAt.signature
 * Deliberately NOT a JWT: our login system accepts any JWT signed with our key.
 */
@Service
public class MediaTokenService {

    private final SecretKeySpec key;
    private final long ttlSeconds;

    public MediaTokenService(@Value("${app.jwt.secret}") String secret,
                             @Value("${app.media.link-minutes}") long minutes) {
        this.key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        this.ttlSeconds = minutes * 60;
    }

    public int ttlSeconds() {
        return (int) ttlSeconds;
    }

    public String create(Long lessonId) {
        long expires = Instant.now().getEpochSecond() + ttlSeconds;
        String payload = lessonId + "." + expires;
        return payload + "." + sign(payload);
    }

    /** Returns the lesson id, or throws 403 if the link is forged, damaged or expired. */
    public Long verify(String token) {
        String[] parts = token.split("\\.");
        if (parts.length != 3) throw invalid();

        String payload = parts[0] + "." + parts[1];
        byte[] expected = sign(payload).getBytes(StandardCharsets.UTF_8);
        byte[] given = parts[2].getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(expected, given)) throw invalid();   // constant-time comparison

        try {
            long expires = Long.parseLong(parts[1]);
            if (expires < Instant.now().getEpochSecond()) throw invalid();
            return Long.valueOf(parts[0]);
        } catch (NumberFormatException e) {
            throw invalid();
        }
    }

    private String sign(String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(key);
            byte[] signature = mac.doFinal(("media|" + payload).getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(signature);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private ResponseStatusException invalid() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, "This link is invalid or has expired");
    }
}