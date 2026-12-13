package com.example.game2048.server.security;

import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Base64;
import java.util.Date;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AccessTokenServiceTest {
    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
    private static final UUID PLAYER = UUID.randomUUID();
    private static final byte[] KEY = key((byte) 7);
    private static final String SECRET = Base64.getEncoder().encodeToString(KEY);
    private final AccessTokenService service = service(SECRET, NOW);

    private static byte[] key(byte value) {
        byte[] bytes = new byte[32];
        Arrays.fill(bytes, value);
        return bytes;
    }

    private static AccessTokenService service(String secret, Instant now) {
        return new AccessTokenService(secret, 3600, Clock.fixed(now, ZoneOffset.UTC));
    }

    private JWTClaimsSet.Builder claims() {
        return new JWTClaimsSet.Builder().issuer("game2048-server").audience("game2048-api")
                .subject(PLAYER.toString()).jwtID(UUID.randomUUID().toString())
                .issueTime(Date.from(NOW)).notBeforeTime(Date.from(NOW))
                .expirationTime(Date.from(NOW.plusSeconds(3600)));
    }

    private String sign(JWTClaimsSet claims, JWSAlgorithm algorithm, String type) throws Exception {
        byte[] signingKey = algorithm.equals(JWSAlgorithm.HS384) ? new byte[48] : KEY;
        SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(algorithm)
                .type(new JOSEObjectType(type)).build(), claims);
        jwt.sign(new MACSigner(signingKey));
        return jwt.serialize();
    }

    @Test void issuesAndVerifiesToken() {
        var token = service.issue(PLAYER);
        assertEquals(PLAYER, service.verify(token.accessToken()));
        assertEquals(NOW.plusSeconds(3600), token.expiresAt());
        assertFalse(token.toString().contains(token.accessToken()));
    }

    @Test void issuesDistinctTokens() {
        assertNotEquals(service.issue(PLAYER).accessToken(), service.issue(PLAYER).accessToken());
    }

    @Test void rejectsDifferentKey() {
        var other = service(Base64.getEncoder().encodeToString(key((byte) 8)), NOW);
        assertThrows(InvalidAccessTokenException.class, () -> other.verify(service.issue(PLAYER).accessToken()));
    }

    @Test void rejectsAtExpiration() {
        var token = service.issue(PLAYER).accessToken();
        assertEquals(PLAYER, service(SECRET, NOW.plusSeconds(3599)).verify(token));
        assertThrows(InvalidAccessTokenException.class, () -> service(SECRET, NOW.plusSeconds(3600)).verify(token));
    }

    @Test void rejectsFutureToken() {
        var token = service.issue(PLAYER).accessToken();
        assertThrows(InvalidAccessTokenException.class, () -> service(SECRET, NOW.minusSeconds(1)).verify(token));
    }

    @Test void rejectsWrongIssuer() throws Exception {
        String token = sign(claims().issuer("other").build(), JWSAlgorithm.HS256, "at+jwt");
        assertThrows(InvalidAccessTokenException.class, () -> service.verify(token));
    }

    @Test void rejectsWrongAudience() throws Exception {
        String token = sign(claims().audience("other").build(), JWSAlgorithm.HS256, "at+jwt");
        assertThrows(InvalidAccessTokenException.class, () -> service.verify(token));
    }

    @Test void rejectsWrongType() throws Exception {
        String token = sign(claims().build(), JWSAlgorithm.HS256, "JWT");
        assertThrows(InvalidAccessTokenException.class, () -> service.verify(token));
    }

    @Test void rejectsWrongAlgorithm() throws Exception {
        String token = sign(claims().build(), JWSAlgorithm.HS384, "at+jwt");
        assertThrows(InvalidAccessTokenException.class, () -> service.verify(token));
    }

    @Test void rejectsInvalidSubject() throws Exception {
        String token = sign(claims().subject("google-subject").build(), JWSAlgorithm.HS256, "at+jwt");
        assertThrows(InvalidAccessTokenException.class, () -> service.verify(token));
    }

    @Test void rejectsMissingExpiration() throws Exception {
        String token = sign(claims().expirationTime(null).build(), JWSAlgorithm.HS256, "at+jwt");
        assertThrows(InvalidAccessTokenException.class, () -> service.verify(token));
    }

    @Test void rejectsMalformedInput() {
        for (String token : new String[]{null, "", "fake-token", "a.b.c", "a".repeat(4097)}) {
            assertThrows(InvalidAccessTokenException.class, () -> service.verify(token));
        }
    }

    @Test void missingConfigurationFailsClosed() {
        var disabled = service("", NOW);
        assertThrows(AccessTokenUnavailableException.class, () -> disabled.issue(PLAYER));
        assertThrows(AccessTokenUnavailableException.class, () -> disabled.verify(service.issue(PLAYER).accessToken()));
    }

    @Test void rejectsInvalidConfiguration() {
        assertThrows(IllegalArgumentException.class, () -> service("not base64!", NOW));
        assertThrows(IllegalArgumentException.class, () -> service("YWJj", NOW));
        assertThrows(IllegalArgumentException.class, () -> new AccessTokenService(SECRET, 59, Clock.systemUTC()));
        assertThrows(IllegalArgumentException.class, () -> new AccessTokenService(SECRET, 86401, Clock.systemUTC()));
    }
    @Test void includesAndVerifiesSessionBinding() {
        UUID session = UUID.randomUUID();
        var token = service.issue(PLAYER, session);
        var verified = service.verifyClaims(token.accessToken());
        assertEquals(PLAYER, verified.playerId());
        assertEquals(session, verified.sessionId());
        assertNull(service.verifyClaims(service.issue(PLAYER).accessToken()).sessionId());
    }
}
