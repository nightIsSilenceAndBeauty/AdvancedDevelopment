package ru.lomg.twitter.users.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.security.converter.RsaKeyConverters;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.Map;
import java.time.Instant;

@Service
public class JwtService {
    private final JwtEncoder encoder;
    private final JwtDecoder decoder;

    public JwtService(
            @Value("${app.jwt-private-key}") Resource privateKey,
            @Value("${app.jwt-public-key}") Resource publicKey) throws IOException {
        try (var privateStream = privateKey.getInputStream();
                var publicStream = publicKey.getInputStream()) {
            var publicRsa = RsaKeyConverters.x509().convert(publicStream);
            encoder = NimbusJwtEncoder.withKeyPair(
                    publicRsa, RsaKeyConverters.pkcs8().convert(privateStream)).build();
            decoder = NimbusJwtDecoder.withPublicKey(publicRsa).build();
        }
    }

    public String issue(long userId, Object roles) {
        Instant now = Instant.now();
        var claims = JwtClaimsSet.builder()
                .subject(Long.toString(userId))
                .issuedAt(now)
                .expiresAt(now.plusSeconds(86400))
                .claim("roles", roles)
                .build();
        return encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();
    }

    public Map<String, Object> read(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw invalidToken();
        }
        try {
            Jwt jwt = decoder.decode(authorization.substring(7));
            if (Long.parseLong(jwt.getSubject()) <= 0 || jwt.getExpiresAt() == null
                    || !jwt.getExpiresAt().isAfter(Instant.now())) {
                throw invalidToken();
            }
            return jwt.getClaims();
        } catch (JwtException | IllegalArgumentException e) {
            throw invalidToken();
        }
    }

    public long userId(String authorization) {
        return Long.parseLong((String) read(authorization).get("sub"));
    }

    private ResponseStatusException invalidToken() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Недействительный токен");
    }
}
