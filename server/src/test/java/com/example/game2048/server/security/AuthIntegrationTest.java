package com.example.game2048.server.security;

import java.util.UUID;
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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "app.auth.jwt.secret=AAECAwQFBgcICQoLDA0ODxAREhMUFRYXGBkaGxwdHh8=")
@ActiveProfiles("test")
class AuthIntegrationTest {
    private static final String LOGIN = "/api/v1/auth/google";
    private static final String BODY = "{\"idToken\":\"test.google.token\"}";
    @Autowired private WebApplicationContext context;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private AccessTokenService tokens;
    @Autowired private ObjectMapper json;
    @MockitoBean private GoogleTokenVerifier google;
    private MockMvc mvc;
    private String subject;

    @BeforeEach
    void setUp() {
        assertEquals("game2048_test", jdbc.queryForObject("SELECT current_database()", String.class));
        subject = "test-auth-" + UUID.randomUUID();
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @AfterEach
    void cleanUp() {
        if (subject != null) {
            jdbc.update("DELETE FROM players WHERE google_subject = ?", subject);
        }
    }

    @Test
    void loginIssuesUsableAccessToken() throws Exception {
        when(google.verify("test.google.token")).thenReturn(subject);
        var result = mvc.perform(post(LOGIN).contentType("application/json").content(BODY))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresAt").exists())
                .andExpect(jsonPath("$.player.nickname").exists())
                .andReturn();
        var response = json.readTree(result.getResponse().getContentAsString());
        String token = response.get("accessToken").asString();
        String id = response.get("player").get("id").asString();
        assertEquals(UUID.fromString(id), tokens.verify(token));
        mvc.perform(get("/api/v1/players/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id));
        assertEquals(1L, countPlayers());
    }

    @Test
    void repeatedLoginKeepsSamePlayer() throws Exception {
        when(google.verify("test.google.token")).thenReturn(subject);
        var first = json.readTree(mvc.perform(post(LOGIN).contentType("application/json").content(BODY))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        var second = json.readTree(mvc.perform(post(LOGIN).contentType("application/json").content(BODY))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertEquals(first.get("player").get("id"), second.get("player").get("id"));
        assertNotEquals(first.get("accessToken"), second.get("accessToken"));
        assertEquals(1L, countPlayers());
    }

    @Test
    void invalidGoogleTokenIsRejected() throws Exception {
        when(google.verify("test.google.token")).thenThrow(new InvalidGoogleTokenException());
        mvc.perform(post(LOGIN).contentType("application/json").content(BODY))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("INVALID_GOOGLE_TOKEN"))
                .andExpect(jsonPath("$.accessToken").doesNotExist());
        assertEquals(0L, countPlayers());
    }

    @Test
    void unavailableGoogleVerificationReturns503() throws Exception {
        when(google.verify("test.google.token")).thenThrow(new GoogleVerificationUnavailableException());
        mvc.perform(post(LOGIN).contentType("application/json").content(BODY))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("GOOGLE_VERIFICATION_UNAVAILABLE"));
        assertEquals(0L, countPlayers());
    }

    @Test
    void blankOrMissingTokenFailsValidation() throws Exception {
        for (String body : new String[]{"{}", "{\"idToken\":\" \"}"}) {
            mvc.perform(post(LOGIN).contentType("application/json").content(body))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                    .andExpect(jsonPath("$.fieldErrors[0].field").value("idToken"));
        }
        verifyNoInteractions(google);
    }

    @Test
    void oversizedTokenFailsValidation() throws Exception {
        mvc.perform(post(LOGIN).contentType("application/json")
                .content("{\"idToken\":\"" + "a".repeat(16385) + "\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        verifyNoInteractions(google);
    }

    @Test
    void malformedJsonFailsBeforeVerification() throws Exception {
        mvc.perform(post(LOGIN).contentType("application/json").content("{"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("MALFORMED_JSON"));
        verifyNoInteractions(google);
    }

    @Test
    void onlyPostLoginIsPublic() throws Exception {
        mvc.perform(get(LOGIN)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/players/me")).andExpect(status().isUnauthorized());
        verifyNoInteractions(google);
    }

    @Test
    void refreshRotatesTokenAndKeepsPlayer() throws Exception {
        var first = loginResponse();
        String oldToken = first.get("refreshToken").asString();
        var next = json.readTree(mvc.perform(post("/api/v1/auth/refresh").contentType("application/json")
                .content(refreshBody(oldToken))).andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andReturn().getResponse().getContentAsString());
        assertNotEquals(oldToken, next.get("refreshToken").asString());
        assertNotEquals(first.get("accessToken"), next.get("accessToken"));
        assertEquals(first.get("player").get("id"), next.get("player").get("id"));
        assertEquals(UUID.fromString(first.get("player").get("id").asString()),
                tokens.verify(next.get("accessToken").asString()));
        mvc.perform(post("/api/v1/auth/refresh").contentType("application/json").content(refreshBody(oldToken)))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
        verify(google, times(1)).verify("test.google.token");
    }

    @Test
    void logoutRevokesOnlyOneSession() throws Exception {
        String first = loginResponse().get("refreshToken").asString();
        String second = loginResponse().get("refreshToken").asString();
        for (int i = 0; i < 2; i++) {
            mvc.perform(post("/api/v1/auth/logout").contentType("application/json").content(refreshBody(first)))
                    .andExpect(status().isNoContent());
        }
        mvc.perform(post("/api/v1/auth/refresh").contentType("application/json").content(refreshBody(first)))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/refresh").contentType("application/json").content(refreshBody(second)))
                .andExpect(status().isOk());
    }

    @Test
    void expiredRefreshTokenIsRejected() throws Exception {
        String token = loginResponse().get("refreshToken").asString();
        jdbc.update("UPDATE refresh_sessions SET created_at = now() - interval '2 days', expires_at = now() - interval '1 day' WHERE player_id IN (SELECT id FROM players WHERE google_subject = ?)", subject);
        mvc.perform(post("/api/v1/auth/refresh").contentType("application/json").content(refreshBody(token)))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
    }

    @Test
    void databaseStoresOnlyRefreshHash() throws Exception {
        var response = loginResponse();
        String token = response.get("refreshToken").asString();
        assertEquals(43, token.length());
        String hash = jdbc.queryForObject("SELECT token_hash FROM refresh_sessions WHERE player_id = ?", String.class,
                UUID.fromString(response.get("player").get("id").asString()));
        assertEquals(java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
                .digest(token.getBytes(java.nio.charset.StandardCharsets.US_ASCII))), hash);
        assertNotEquals(token, hash);
        assertTrue(java.time.Instant.parse(response.get("refreshExpiresAt").asString()).isAfter(java.time.Instant.now()));
    }

    @Test
    void unknownRefreshTokenIsRejected() throws Exception {
        mvc.perform(post("/api/v1/auth/refresh").contentType("application/json").content(refreshBody("A".repeat(43))))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
        verifyNoInteractions(google);
    }

    @Test
    void refreshRequiresNonBlankToken() throws Exception {
        mvc.perform(post("/api/v1/auth/refresh").contentType("application/json").content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    private tools.jackson.databind.JsonNode loginResponse() throws Exception {
        when(google.verify("test.google.token")).thenReturn(subject);
        return json.readTree(mvc.perform(post(LOGIN).contentType("application/json").content(BODY))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    private String refreshBody(String token) {
        return "{\"refreshToken\":\"" + token + "\"}";
    }

    private long countPlayers() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM players WHERE google_subject = ?", Long.class, subject);
    }
}
