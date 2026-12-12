package com.financetrack.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Clock;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.beans.factory.annotation.Value;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerMapping;

/**
 * Per-IP, fixed-window limits for a single local/demo instance.
 * Login/registration share a stricter bucket. Uses the actual remote socket address;
 * deliberately does not trust user-supplied X-Forwarded-For headers.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 50)
public class ApiRateLimitFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(ApiRateLimitFilter.class);
    private static final long WINDOW_MILLIS = 60_000L;
    // Conservative defaults stay active in normal deployments.
    // A local benchmark can temporarily raise only the general bucket.
    @Value("${FINANCETRACK_RATE_LIMIT_AUTH:10}")
    private int authLimit = 10;
    @Value("${FINANCETRACK_RATE_LIMIT_GENERAL:120}")
    private int generalLimit = 120;

    private record Window(long start, int count) {}
    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();
    private final AtomicLong requests = new AtomicLong();
    private final Clock clock;

    public ApiRateLimitFilter() { this(Clock.systemUTC()); }
    // Package-private for deterministic unit tests.
    ApiRateLimitFilter(Clock clock) { this.clock = clock; }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return !path.startsWith("/api/v1/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
            HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long start = System.nanoTime();
        String path = request.getRequestURI();
        boolean auth = path.equals("/api/v1/auth/login")
                || path.equals("/api/v1/auth/register");
        String ip = request.getRemoteAddr();
        if (ip == null || ip.isBlank()) ip = "unknown";
        final String key = ip + (auth ? "|auth" : "|api");
        final long now = clock.millis();
        final int limit = Math.max(1, auth ? authLimit : generalLimit);

        Window window = windows.compute(key, (ignored, previous) -> {
            if (previous == null || now - previous.start >= WINDOW_MILLIS
                    || now < previous.start) {
                return new Window(now, 1);
            }
            return new Window(previous.start, previous.count + 1);
        });

        try {
            if (window.count > limit) {
                long seconds = Math.max(1L, (window.start + WINDOW_MILLIS - now + 999L) / 1000L);
                response.setStatus(429);
                response.setHeader("Retry-After", Long.toString(seconds));
                response.setHeader("Cache-Control", "no-store");
                response.setContentType("application/json");
                response.getWriter().write("{\"status\":429,\"message\":\"Too many requests; retry later\"}");
                return;
            }
            chain.doFilter(request, response);
        } finally {
            // Log only the route template, method/status/duration. Never log tokens,
            // credential bodies, query strings, or raw customer identifiers.
            Object route = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
            String pattern = route instanceof String ? (String) route : "unmatched";
            long millis = (System.nanoTime() - start) / 1_000_000L;
            log.info("event=http_request method={} route={} status={} duration_ms={}",
                    request.getMethod(), pattern, response.getStatus(), millis);
            if (requests.incrementAndGet() % 512 == 0) {
                // Periodic expiry prevents a slowly growing map of inactive clients.
                windows.entrySet().removeIf(entry ->
                        now - entry.getValue().start >= WINDOW_MILLIS);
            }
        }
    }
}
