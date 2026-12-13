package ru.lomg.twitter.messages.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.security.converter.RsaKeyConverters;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.Map;
import ru.lomg.twitter.messages.client.UsersClient;

import java.time.Instant;
import java.util.HashMap;

@Service
public class JwtService {
    private final JwtDecoder decoder;
    private final UsersClient users;

    public JwtService(@Value("${app.jwt-public-key}") Resource publicKey, UsersClient users)
            throws IOException {
        this.users = users;
        try (var stream = publicKey.getInputStream()) {
            decoder = NimbusJwtDecoder.withPublicKey(RsaKeyConverters.x509().convert(stream)).build();
        }
    }

    public Map<String, Object> read(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw invalidToken();
        }
        Jwt jwt;
        long userId;
        try {
            jwt = decoder.decode(authorization.substring(7));
            userId = Long.parseLong(jwt.getSubject());
        } catch (JwtException | IllegalArgumentException e) {
            throw invalidToken();
        }
        if (userId <= 0 || jwt.getExpiresAt() == null || !jwt.getExpiresAt().isAfter(Instant.now())) {
            throw invalidToken();
        }
        var access = users.access(userId);
        if (!access.active()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Аккаунт недоступен");
        }
        Map<String, Object> claims = new HashMap<>(jwt.getClaims());
        claims.put("roles", access.roles());
        return claims;
    }

    public long userId(String authorization) {
        return Long.parseLong((String) read(authorization).get("sub"));
    }

    private ResponseStatusException invalidToken() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Недействительный токен");
    }
}
