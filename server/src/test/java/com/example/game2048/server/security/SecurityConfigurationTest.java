package com.example.game2048.server.security;

import java.util.List;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import com.example.game2048.server.service.PlayerService;
import org.springframework.jdbc.core.JdbcTemplate;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "app.auth.jwt.secret=AAECAwQFBgcICQoLDA0ODxAREhMUFRYXGBkaGxwdHh8=")
@ActiveProfiles("test")
class SecurityConfigurationTest {
    private static final String BOARDS = "/api/v1/boards";
    private static final String ME = "/api/v1/players/me";
    @Autowired private WebApplicationContext context;
    @Autowired private AccessTokenService tokens;
    @Autowired private PlayerService players;
    @Autowired private JdbcTemplate jdbc;
    private static final String TEST_KEY = "AAECAwQFBgcICQoLDA0ODxAREhMUFRYXGBkaGxwdHh8=";
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void publicEndpointsRemainAccessible() throws Exception {
        for (String path : List.of("/actuator/health", BOARDS, BOARDS + "/standard",
                BOARDS + "/square-4", BOARDS + "/square-4/leaderboard")) {
            mvc.perform(get(path)).andExpect(status().isOk());
        }
    }

    @Test
    void allProtectedEndpointsRequireAuthentication() throws Exception {
        for (var request : List.of(get(ME), patch(ME + "/nickname"), get(BOARDS + "/my"),
                post(BOARDS), post(BOARDS + "/square-4/hide"),
                post(BOARDS + "/square-4/publish"), post(BOARDS + "/square-4/leaderboard"))) {
            mvc.perform(request).andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"))
                    .andExpect(header().string("WWW-Authenticate", "Bearer"))
                    .andExpect(header().string("Cache-Control", "no-store"));
        }
    }

    @Test
    void forgedHeadersDoNotAuthenticate() throws Exception {
        mvc.perform(get(ME).header("X-Player-Id", UUID.randomUUID().toString())
                .header("Authorization", "Bearer fake-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void basicAuthenticationIsDisabled() throws Exception {
        mvc.perform(get(ME).header("Authorization", "Basic dXNlcjpwYXNzd29yZA=="))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"));
    }

    @Test
    void unknownRoutesAreDeniedByDefault() throws Exception {
        mvc.perform(get("/api/v1/unknown/route")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/unknown/route").with(user(UUID.randomUUID().toString())))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
    }

    @Test
    void authenticatedTestIdentityReachesController() throws Exception {
        mvc.perform(get(ME).with(user(UUID.randomUUID().toString())))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("PLAYER_NOT_FOUND"));
    }

    @Test
    void authenticatedRequestWithoutCsrfReachesValidation() throws Exception {
        mvc.perform(patch(ME + "/nickname").with(user(UUID.randomUUID().toString()))
                .contentType("application/json").content("{\"nickname\":\"\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void anonymousRequestsDoNotCreateSession() throws Exception {
        var result = mvc.perform(get(ME)).andExpect(status().isUnauthorized()).andReturn();
        assertNull(result.getRequest().getSession(false));
        assertNull(result.getResponse().getHeader("Set-Cookie"));
    }

    @Test
    void realAccessTokenAuthenticatesExistingPlayer() throws Exception {
        assertEquals("game2048_test", jdbc.queryForObject("SELECT current_database()", String.class));
        UUID id = players.getOrCreatePlayer("test-token-" + UUID.randomUUID()).id();
        try {
            String token = tokens.issue(id).accessToken();
            var result = mvc.perform(get(ME).header("Authorization", "Bearer " + token)
                    .header("X-Player-Id", UUID.randomUUID().toString()))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id.toString())).andReturn();
            assertNull(result.getRequest().getSession(false));
            assertNull(result.getResponse().getHeader("Set-Cookie"));
            mvc.perform(get(ME)).andExpect(status().isUnauthorized());
        } finally {
            jdbc.update("DELETE FROM players WHERE id = ?", id);
        }
    }

    @Test
    void expiredAccessTokenIsRejected() throws Exception {
        var past = new AccessTokenService(TEST_KEY, 60,
                Clock.fixed(Instant.now().minusSeconds(120), ZoneOffset.UTC));
        mvc.perform(get(ME).header("Authorization", "Bearer " + past.issue(UUID.randomUUID()).accessToken()))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"));
    }

    @Test
    void tokenSignedByAnotherKeyIsRejected() throws Exception {
        byte[] foreign = new byte[32];
        var other = new AccessTokenService(Base64.getEncoder().encodeToString(foreign), 3600);
        mvc.perform(get(ME).header("Authorization", "Bearer " + other.issue(UUID.randomUUID()).accessToken()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void validTokenWithUnknownPlayerReachesService() throws Exception {
        String token = tokens.issue(UUID.randomUUID()).accessToken();
        mvc.perform(get(ME).header("Authorization", "bearer " + token))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("PLAYER_NOT_FOUND"));
    }

    @Test
    void malformedAuthorizationDoesNotFallBackToAnonymous() throws Exception {
        for (String value : List.of("Bearer", "Bearer ", "Bearer fake-token", "Basic abc", "Bearer a.b.c,d.e.f")) {
            mvc.perform(get(BOARDS).header("Authorization", value)).andExpect(status().isUnauthorized());
        }
    }

    @Test
    void duplicateAuthorizationHeadersAreRejected() throws Exception {
        String token = tokens.issue(UUID.randomUUID()).accessToken();
        mvc.perform(get(ME).header("Authorization", "Bearer " + token, "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void validTokenDoesNotBypassDenyAll() throws Exception {
        String token = tokens.issue(UUID.randomUUID()).accessToken();
        mvc.perform(get("/api/v1/unknown/route").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
    }
}
