package com.example.game2048.server.security;

import com.example.game2048.server.service.AuthMaintenance;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "app.auth.jwt.secret=AAECAwQFBgcICQoLDA0ODxAREhMUFRYXGBkaGxwdHh8=",
        "app.auth.jwt.require-session-binding=true", "app.auth.google.nonce-required=true"})
@ActiveProfiles("test")
class HardenedAuthIntegrationTest {
    @Autowired private JdbcTemplate jdbc;
    @Autowired private WebApplicationContext context;
    @Autowired private ObjectMapper json;
    @Autowired private AuthMaintenance maintenance;
    @Autowired private AccessTokenService tokens;
    @MockitoBean private GoogleTokenVerifier google;
    private MockMvc mvc;
    private String subject;
    private final List<String> nonceHashes = new ArrayList<>();

    @BeforeEach void setup() {
        assertEquals("game2048_test", jdbc.queryForObject("SELECT current_database()", String.class));
        subject = "test-hardened-" + UUID.randomUUID();
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @AfterEach void cleanup() {
        if (subject != null) jdbc.update("DELETE FROM players WHERE google_subject = ?", subject);
        for (String hash : nonceHashes) jdbc.update("DELETE FROM auth_login_challenges WHERE nonce_hash = ?", hash);
    }

    private String challenge() throws Exception {
        var result = mvc.perform(post("/api/v1/auth/challenge"))
                .andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"))
                .andReturn().getResponse().getContentAsString();
        String nonce = json.readTree(result).get("nonce").asString();
        assertTrue(OpaqueToken.valid(nonce));
        nonceHashes.add(OpaqueToken.hash(nonce));
        when(google.verify("test.google.token", nonce)).thenReturn(subject);
        return nonce;
    }

    private static String loginBody(String nonce) {
        return "{\"idToken\":\"test.google.token\",\"nonce\":\"" + nonce + "\"}";
    }

    private static String refreshBody(String token) { return "{\"refreshToken\":\"" + token + "\"}"; }

    private tools.jackson.databind.JsonNode login(String nonce) throws Exception {
        return json.readTree(mvc.perform(post("/api/v1/auth/google").contentType("application/json")
                .content(loginBody(nonce))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    @Test void challengeIsOneUseAndMissingNonceIsRejected() throws Exception {
        mvc.perform(post("/api/v1/auth/google").contentType("application/json").content("{\"idToken\":\"test.google.token\"}"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(google);
        String nonce = challenge();
        assertEquals(1L, jdbc.queryForObject("SELECT COUNT(*) FROM auth_login_challenges WHERE nonce_hash = ?", Long.class, OpaqueToken.hash(nonce)));
        login(nonce);
        mvc.perform(post("/api/v1/auth/google").contentType("application/json").content(loginBody(nonce)))
                .andExpect(status().isUnauthorized());
        assertEquals(1L, jdbc.queryForObject("SELECT COUNT(*) FROM refresh_sessions s JOIN players p ON p.id=s.player_id WHERE p.google_subject=?", Long.class, subject));
    }

    @Test void expiredChallengeAndCleanup() throws Exception {
        String nonce = challenge();
        jdbc.update("UPDATE auth_login_challenges SET expires_at = clock_timestamp() - INTERVAL '1 second' WHERE nonce_hash = ?", OpaqueToken.hash(nonce));
        mvc.perform(post("/api/v1/auth/google").contentType("application/json").content(loginBody(nonce)))
                .andExpect(status().isUnauthorized());
        maintenance.cleanExpired();
        assertEquals(0L, jdbc.queryForObject("SELECT COUNT(*) FROM auth_login_challenges WHERE nonce_hash = ?", Long.class, OpaqueToken.hash(nonce)));
        assertEquals(0L, jdbc.queryForObject("SELECT COUNT(*) FROM players WHERE google_subject=?", Long.class, subject));
    }

    @Test void replayRevokesAllTokensOfThatSessionButNotOtherDevices() throws Exception {
        var first = login(challenge());
        var other = login(challenge());
        String originalRefresh = first.get("refreshToken").asString();
        String access = first.get("accessToken").asString();
        mvc.perform(get("/api/v1/players/me").header("Authorization", "Bearer " + access)).andExpect(status().isOk());
        var rotated = json.readTree(mvc.perform(post("/api/v1/auth/refresh").contentType("application/json")
                .content(refreshBody(originalRefresh))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        mvc.perform(post("/api/v1/auth/refresh").contentType("application/json").content(refreshBody(originalRefresh)))
                .andExpect(status().isUnauthorized());
        for (String jwt : List.of(access, rotated.get("accessToken").asString())) {
            mvc.perform(get("/api/v1/players/me").header("Authorization", "Bearer " + jwt)).andExpect(status().isUnauthorized());
        }
        mvc.perform(post("/api/v1/auth/refresh").contentType("application/json").content(refreshBody(rotated.get("refreshToken").asString())))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/players/me").header("Authorization", "Bearer " + other.get("accessToken").asString())).andExpect(status().isOk());
    }

    @Test void logoutInvalidatesBoundJwtAndLegacyJwtIsNotAccepted() throws Exception {
        var response = login(challenge());
        String jwt = response.get("accessToken").asString();
        UUID player = UUID.fromString(response.get("player").get("id").asString());
        mvc.perform(get("/api/v1/players/me").header("Authorization", "Bearer " + tokens.issue(player).accessToken()))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/logout").contentType("application/json").content(refreshBody(response.get("refreshToken").asString())))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/players/me").header("Authorization", "Bearer " + jwt)).andExpect(status().isUnauthorized());
    }
    @Test void cleanupRemovesExpiredSessionAndKeepsActiveSession() throws Exception {
        var expired = login(challenge());
        var active = login(challenge());
        var oldId = tokens.verifyClaims(expired.get("accessToken").asString()).sessionId();
        var activeId = tokens.verifyClaims(active.get("accessToken").asString()).sessionId();
        jdbc.update("UPDATE refresh_sessions SET created_at=clock_timestamp()-INTERVAL '2 days', expires_at=clock_timestamp()-INTERVAL '1 day' WHERE id=?", oldId);
        maintenance.cleanExpired();
        assertEquals(0L, jdbc.queryForObject("SELECT COUNT(*) FROM refresh_sessions WHERE id=?", Long.class, oldId));
        assertEquals(1L, jdbc.queryForObject("SELECT COUNT(*) FROM refresh_sessions WHERE id=?", Long.class, activeId));
    }
}
