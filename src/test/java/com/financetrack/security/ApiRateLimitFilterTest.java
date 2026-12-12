package com.financetrack.security;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.*;

class ApiRateLimitFilterTest {
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-12T10:00:00Z"), ZoneOffset.UTC);

    private MockHttpServletResponse request(ApiRateLimitFilter limiter, String path,
            String method, String ip) throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest(method, path);
        req.setRemoteAddr(ip);
        MockHttpServletResponse response = new MockHttpServletResponse();
        limiter.doFilter(req, response, new MockFilterChain());
        return response;
    }

    @Test
    void blocksEleventhAuthRequest() throws Exception {
        ApiRateLimitFilter f = new ApiRateLimitFilter(clock);
        for (int i = 0; i < 10; i++) {
            assertEquals(200, request(f, "/api/v1/auth/login", "POST", "192.0.2.1").getStatus());
        }
        var rejected = request(f, "/api/v1/auth/login", "POST", "192.0.2.1");
        assertEquals(429, rejected.getStatus());
        assertEquals("60", rejected.getHeader("Retry-After"));
        assertTrue(rejected.getContentAsString().contains("Too many requests"));
    }

    @Test
    void registerSharesLoginBucket() throws Exception {
        ApiRateLimitFilter f = new ApiRateLimitFilter(clock);
        for (int i = 0; i < 10; i++) {
            request(f, "/api/v1/auth/login", "POST", "192.0.2.2");
        }
        assertEquals(429, request(f, "/api/v1/auth/register", "POST", "192.0.2.2").getStatus());
    }

    @Test
    void remoteAddressesHaveIndependentBuckets() throws Exception {
        ApiRateLimitFilter f = new ApiRateLimitFilter(clock);
        for (int i = 0; i < 10; i++) {
            request(f, "/api/v1/auth/login", "POST", "192.0.2.3");
        }
        assertEquals(200, request(f, "/api/v1/auth/login", "POST", "192.0.2.4").getStatus());
    }

    @Test
    void generalApiHasSeparateHigherLimit() throws Exception {
        ApiRateLimitFilter f = new ApiRateLimitFilter(clock);
        for (int i = 0; i < 120; i++) {
            assertEquals(200, request(f, "/api/v1/expenses", "GET", "192.0.2.5").getStatus());
        }
        assertEquals(429, request(f, "/api/v1/loans", "GET", "192.0.2.5").getStatus());
    }

    @Test
    void nonApiRoutesAreNotThrottled() throws Exception {
        ApiRateLimitFilter f = new ApiRateLimitFilter(clock);
        for (int i = 0; i < 125; i++) {
            assertEquals(200, request(f, "/v3/api-docs", "GET", "192.0.2.6").getStatus());
        }
    }
}
