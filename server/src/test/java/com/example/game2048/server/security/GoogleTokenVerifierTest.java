package com.example.game2048.server.security;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPublicKey;
import java.time.Clock;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import static org.junit.jupiter.api.Assertions.*;

class GoogleTokenVerifierTest {
    private static final String CLIENT = "test.apps.googleusercontent.com";
    private static KeyPair trusted;
    private static KeyPair foreign;
    private static GoogleTokenVerifier verifier;

    @BeforeAll
    static void setup() throws Exception {
        var generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        trusted = generator.generateKeyPair();
        foreign = generator.generateKeyPair();
        verifier = new GoogleTokenVerifier(CLIENT,
                NimbusJwtDecoder.withPublicKey((RSAPublicKey) trusted.getPublic()).build(),
                Clock.systemUTC());
    }

    private JWTClaimsSet.Builder claims() {
        return new JWTClaimsSet.Builder().issuer("https://accounts.google.com")
                .audience(CLIENT).subject("google-subject-123")
                .issueTime(Date.from(Instant.now().minusSeconds(10)))
                .expirationTime(Date.from(Instant.now().plusSeconds(600)));
    }

    private String sign(JWTClaimsSet.Builder claims, KeyPair key) throws Exception {
        var jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), claims.build());
        jwt.sign(new RSASSASigner(key.getPrivate()));
        return jwt.serialize();
    }

    @Test void acceptsValidSignatureAndSubject() throws Exception {
        assertEquals("google-subject-123", verifier.verify(sign(claims(), trusted)));
    }
    @Test void acceptsAlternativeGoogleIssuer() throws Exception {
        assertEquals("google-subject-123", verifier.verify(sign(claims().issuer("accounts.google.com"), trusted)));
    }
    @Test void rejectsForeignSignature() throws Exception {
        String token = sign(claims(), foreign);
        assertThrows(InvalidGoogleTokenException.class, () -> verifier.verify(token));
    }
    @Test void rejectsWrongIssuer() throws Exception {
        String token = sign(claims().issuer("https://example.org"), trusted);
        assertThrows(InvalidGoogleTokenException.class, () -> verifier.verify(token));
    }
    @Test void rejectsWrongAudience() throws Exception {
        String token = sign(claims().audience("another-client"), trusted);
        assertThrows(InvalidGoogleTokenException.class, () -> verifier.verify(token));
    }
    @Test void rejectsMultipleAudiences() throws Exception {
        String token = sign(claims().audience(List.of(CLIENT, "another-client")), trusted);
        assertThrows(InvalidGoogleTokenException.class, () -> verifier.verify(token));
    }
    @Test void rejectsExpiredTokenEvenWithinClockSkew() throws Exception {
        String token = sign(claims().expirationTime(Date.from(Instant.now().minusSeconds(5))), trusted);
        assertThrows(InvalidGoogleTokenException.class, () -> verifier.verify(token));
    }
    @Test void rejectsMissingExpiration() throws Exception {
        String token = sign(claims().expirationTime(null), trusted);
        assertThrows(InvalidGoogleTokenException.class, () -> verifier.verify(token));
    }
    @Test void rejectsFutureNotBefore() throws Exception {
        String token = sign(claims().notBeforeTime(Date.from(Instant.now().plusSeconds(300))), trusted);
        assertThrows(InvalidGoogleTokenException.class, () -> verifier.verify(token));
    }
    @Test void rejectsMissingSubject() throws Exception {
        String token = sign(claims().subject(null), trusted);
        assertThrows(InvalidGoogleTokenException.class, () -> verifier.verify(token));
    }
    @Test void rejectsMalformedInput() {
        for (String token : new String[]{null, "", "fake-token", "a.b.", "x".repeat(16385)}) {
            assertThrows(InvalidGoogleTokenException.class, () -> verifier.verify(token));
        }
    }
    @Test void missingConfigurationFailsClosed() {
        var disabled = new GoogleTokenVerifier("", null, Clock.systemUTC());
        assertThrows(GoogleVerificationUnavailableException.class, () -> disabled.verify("a.b.c"));
    }
    @Test void decoderFailureFailsClosed() {
        var unavailable = new GoogleTokenVerifier(CLIENT, token -> { throw new JwtException("internal detail"); }, Clock.systemUTC());
        assertThrows(GoogleVerificationUnavailableException.class, () -> unavailable.verify("a.b.c"));
    }
    @Test void verifiesSignedNonceWithoutCoercion() throws Exception {
        String nonce = OpaqueToken.generate();
        assertEquals("google-subject-123", verifier.verify(sign(claims().claim("nonce", nonce), trusted), nonce));
        String missing = sign(claims(), trusted);
        String mismatch = sign(claims().claim("nonce", OpaqueToken.generate()), trusted);
        String wrongType = sign(claims().claim("nonce", 12), trusted);
        assertThrows(InvalidGoogleTokenException.class, () -> verifier.verify(missing, nonce));
        assertThrows(InvalidGoogleTokenException.class, () -> verifier.verify(mismatch, nonce));
        assertThrows(InvalidGoogleTokenException.class, () -> verifier.verify(wrongType, nonce));
    }
}
