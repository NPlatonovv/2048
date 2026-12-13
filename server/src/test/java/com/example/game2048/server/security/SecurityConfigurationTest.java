package com.example.game2048.server.security;

import java.util.List;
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

@SpringBootTest
@ActiveProfiles("test")
class SecurityConfigurationTest {
    private static final String BOARDS = "/api/v1/boards";
    private static final String ME = "/api/v1/players/me";
    @Autowired private WebApplicationContext context;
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
}
