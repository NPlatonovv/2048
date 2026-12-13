package com.example.game2048.server.security;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.text.ParseException;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public final class AccessTokenService {
    private static final String ISSUER = "game2048-server";
    private static final String AUDIENCE = "game2048-api";
    private static final JOSEObjectType TYPE = new JOSEObjectType("at+jwt");
    private static final int MAX_TOKEN_LENGTH = 4096;
    private final byte[] key;
    private final long ttlSeconds;
    private final Clock clock;

    @Autowired
    public AccessTokenService(
            @Value("${app.auth.jwt.secret:}") String secret,
            @Value("${app.auth.jwt.ttl-seconds:3600}") long ttlSeconds) {
        this(secret, ttlSeconds, Clock.systemUTC());
    }

    AccessTokenService(String secret, long ttlSeconds, Clock clock) {
        if (ttlSeconds < 60 || ttlSeconds > 86400) {
            throw new IllegalArgumentException("JWT lifetime must be between 60 and 86400 seconds");
        }
        this.ttlSeconds = ttlSeconds;
        this.clock = Objects.requireNonNull(clock);
        if (secret == null || secret.isBlank()) {
            this.key = null;
        } else {
            byte[] decoded;
            try {
                decoded = Base64.getDecoder().decode(secret);
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException("JWT secret must be valid Base64");
            }
            if (decoded.length < 32) {
                throw new IllegalArgumentException("JWT secret must contain at least 32 bytes");
            }
            this.key = decoded;
        }
    }

    public IssuedToken issue(UUID playerId) {
        return issue(playerId, null);
    }

    public IssuedToken issue(UUID playerId, UUID sessionId) {
        requireConfigured();
        Objects.requireNonNull(playerId);
        Instant now = clock.instant().truncatedTo(ChronoUnit.SECONDS);
        Instant expires = now.plusSeconds(ttlSeconds);
        JWTClaimsSet.Builder builder = new JWTClaimsSet.Builder()
                .issuer(ISSUER)
                .audience(AUDIENCE)
                .subject(playerId.toString())
                .issueTime(Date.from(now))
                .notBeforeTime(Date.from(now))
                .expirationTime(Date.from(expires))
                .jwtID(UUID.randomUUID().toString());
        if (sessionId != null) builder.claim("sid", sessionId.toString());
        JWTClaimsSet claims = builder.build();
        SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.HS256)
                .type(TYPE).build(), claims);
        try {
            jwt.sign(new MACSigner(key));
            return new IssuedToken(jwt.serialize(), expires);
        } catch (JOSEException ex) {
            throw new AccessTokenUnavailableException();
        }
    }

    public UUID verify(String token) {
        return verifyClaims(token).playerId();
    }

    public VerifiedToken verifyClaims(String token) {
        requireConfigured();
        if (token == null || token.length() > MAX_TOKEN_LENGTH
                || !token.matches("[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+")) {
            throw new InvalidAccessTokenException();
        }
        try {
            SignedJWT jwt = SignedJWT.parse(token);
            if (!JWSAlgorithm.HS256.equals(jwt.getHeader().getAlgorithm())
                    || !TYPE.equals(jwt.getHeader().getType())
                    || !jwt.verify(new MACVerifier(key))) {
                throw new InvalidAccessTokenException();
            }
            JWTClaimsSet claims = jwt.getJWTClaimsSet();
            Instant now = clock.instant();
            Date issued = claims.getIssueTime();
            Date expires = claims.getExpirationTime();
            Date notBefore = claims.getNotBeforeTime();
            if (!ISSUER.equals(claims.getIssuer())
                    || !List.of(AUDIENCE).equals(claims.getAudience())
                    || issued == null || expires == null || notBefore == null
                    || issued.toInstant().isAfter(now) || notBefore.toInstant().isAfter(now)
                    || !expires.toInstant().isAfter(now)
                    || !expires.after(issued) || !notBefore.equals(issued)
                    || expires.toInstant().isAfter(issued.toInstant().plusSeconds(86400))) {
                throw new InvalidAccessTokenException();
            }
            canonicalUuid(claims.getJWTID());
            UUID playerId = canonicalUuid(claims.getSubject());
            Object session = claims.getClaim("sid");
            if (session != null && !(session instanceof String)) throw new InvalidAccessTokenException();
            return new VerifiedToken(playerId, session == null ? null : canonicalUuid((String) session));
        } catch (ParseException | JOSEException | IllegalArgumentException ex) {
            throw new InvalidAccessTokenException();
        }
    }

    private static UUID canonicalUuid(String value) {
        if (value == null) {
            throw new InvalidAccessTokenException();
        }
        UUID uuid = UUID.fromString(value);
        if (!uuid.toString().equals(value)) {
            throw new InvalidAccessTokenException();
        }
        return uuid;
    }

    private void requireConfigured() {
        if (key == null) {
            throw new AccessTokenUnavailableException();
        }
    }

    public record VerifiedToken(UUID playerId, UUID sessionId) {}

    public record IssuedToken(String accessToken, Instant expiresAt) {
        @Override
        public String toString() {
            return "IssuedToken[accessToken=REDACTED, expiresAt=" + expiresAt + "]";
        }
    }
}
