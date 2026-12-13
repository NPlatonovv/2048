package com.example.game2048.server.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.*;

class AccessTokenAuthenticationFilterTest {
    @Test
    void unconfiguredTokenServiceReturns503WithoutContinuing() throws Exception {
        var filter = new AccessTokenAuthenticationFilter(new AccessTokenService("", 3600),
                new SecurityErrorHandler(new ObjectMapper()));
        var request = new MockHttpServletRequest("GET", "/api/v1/players/me");
        request.addHeader("Authorization", "Bearer a.b.c");
        var response = new MockHttpServletResponse();
        try {
            filter.doFilter(request, response, (req, res) -> fail("Filter chain must not continue"));
            assertEquals(503, response.getStatus());
            assertTrue(response.getContentAsString().contains("ACCESS_TOKEN_UNAVAILABLE"));
            assertNull(SecurityContextHolder.getContext().getAuthentication());
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}
