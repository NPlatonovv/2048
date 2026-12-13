package com.example.game2048.server.security;

import java.time.Clock;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

@Component
public final class GoogleTokenVerifier {
    private static final String GOOGLE_JWKS = "https://www.googleapis.com/oauth2/v3/certs";
    private static final int MAX_TOKEN_LENGTH = 16384;
    private final String clientId;
    private final JwtDecoder decoder;
    private final Clock clock;

    @Autowired
    public GoogleTokenVerifier(@Value("${app.auth.google.client-id:}") String clientId) {
        this(clientId, clientId.isBlank() ? null : googleDecoder(), Clock.systemUTC());
    }

    GoogleTokenVerifier(String clientId, JwtDecoder decoder, Clock clock) {
        this.clientId = clientId;
        this.decoder = decoder;
        this.clock = clock;
    }

    private static JwtDecoder googleDecoder() {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(5000);
        return NimbusJwtDecoder.withJwkSetUri(GOOGLE_JWKS)
                .restOperations(new RestTemplate(factory))
                .build();
    }

    public String verify(String token) { return verify(token, null); }

    public String verify(String token, String expectedNonce) {
        if (clientId.isBlank() || decoder == null) {
            throw new GoogleVerificationUnavailableException();
        }
        if (token == null || token.isBlank() || token.length() > MAX_TOKEN_LENGTH
                || !token.matches("[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+")) {
            throw new InvalidGoogleTokenException();
        }
        final Jwt jwt;
        try {
            jwt = decoder.decode(token);
        } catch (BadJwtException ex) {
            throw new InvalidGoogleTokenException();
        } catch (JwtException ex) {
            throw new GoogleVerificationUnavailableException();
        }
        String issuer = jwt.getClaimAsString("iss");
        String subject = jwt.getSubject();
        Instant now = clock.instant();
        if (!("https://accounts.google.com".equals(issuer) || "accounts.google.com".equals(issuer))
                || jwt.getAudience() == null || !jwt.getAudience().equals(java.util.List.of(clientId))
                || jwt.getExpiresAt() == null || !jwt.getExpiresAt().isAfter(now)
                || (jwt.getNotBefore() != null && jwt.getNotBefore().isAfter(now))
                || subject == null || subject.isBlank() || subject.length() > 255
                || !subject.equals(subject.strip()) || subject.chars().anyMatch(Character::isISOControl)) {
            throw new InvalidGoogleTokenException();
        }
        if (expectedNonce != null && (!OpaqueToken.valid(expectedNonce)
                || !expectedNonce.equals(jwt.getClaims().get("nonce")))) {
            throw new InvalidGoogleTokenException();
        }
        return subject;
    }
}
