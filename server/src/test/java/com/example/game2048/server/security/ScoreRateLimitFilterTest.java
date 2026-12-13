package com.example.game2048.server.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.ObjectMapper;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class ScoreRateLimitFilterTest {
    private final ScoreRateLimitFilter filter = new ScoreRateLimitFilter(new AuthRateLimiter(2, 4, 10), new SecurityErrorHandler(new ObjectMapper()));

    private MockHttpServletResponse invoke(String method, String path, int bytes, AtomicInteger forwarded) throws Exception {
        var request = new MockHttpServletRequest(method, path);
        request.setRemoteAddr("127.0.0.1");
        if (bytes > 0) request.setContent(new byte[bytes]);
        var response = new MockHttpServletResponse();
        filter.doFilter(request, response, (req, res) -> forwarded.incrementAndGet());
        return response;
    }

    @Test void onlyScoreSubmissionsUseQuota() throws Exception {
        AtomicInteger forwarded = new AtomicInteger();
        String path = "/api/v1/boards/square-4/leaderboard";
        for (int i=0;i<5;i++) assertEquals(200, invoke("GET", path, 0, forwarded).getStatus());
        assertEquals(200, invoke("POST", path, 0, forwarded).getStatus());
        assertEquals(200, invoke("POST", path, 0, forwarded).getStatus());
        var limited = invoke("POST", path, 0, forwarded);
        assertEquals(429, limited.getStatus());
        assertNotNull(limited.getHeader("Retry-After"));
        assertEquals(7, forwarded.get());
    }

    @Test void declaredOversizedScoreBodyIsRejected() throws Exception {
        AtomicInteger forwarded = new AtomicInteger();
        assertEquals(413, invoke("POST", "/api/v1/boards/square-4/leaderboard", 32769, forwarded).getStatus());
        assertEquals(0, forwarded.get());
    }
}
