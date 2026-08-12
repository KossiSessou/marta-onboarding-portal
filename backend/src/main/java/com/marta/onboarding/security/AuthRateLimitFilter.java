package com.marta.onboarding.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Throttles the unauthenticated auth endpoints.
 *
 * There was no rate limiting anywhere, which matters most for {@code /api/auth/activate}: §7.1
 * specifies an 8-character activation code, and 8 characters over a 31-symbol alphabet is only safe
 * because it is single-use, short-lived, *and* not guessable at volume. Without throttling, the
 * codes are brute-forceable, and login is open to credential stuffing.
 *
 * A fixed-window counter in memory, keyed on client IP + path. Deliberately simple: this is a
 * single-instance-friendly speed bump, not a distributed quota. If the app is scaled horizontally
 * this needs to move to Redis or the ingress — noted rather than pretended otherwise.
 */
@Slf4j
// DISABLED FOR THE CIO DEMO. The IP key means everyone behind one office NAT shares a bucket, so a
// room signing in at once tripped the 10-per-15-minutes login limit and got locked out.
//
// TO RE-ENABLE: uncomment @Component below. Nothing else references this class — it registers
// itself as a servlet filter through component scanning, so the annotation is the whole switch.
// Do re-enable it: /api/auth/activate is an 8-character code and throttling is what makes it
// safe to guess against.
// @Component
@Order(1)
@RequiredArgsConstructor
public class AuthRateLimitFilter extends OncePerRequestFilter {

    /** Path prefix → (max attempts, window). Tighter on the guessable-token endpoints. */
    private static final Map<String, Limit> LIMITS = new LinkedHashMap<>();

    static {
        LIMITS.put("/api/auth/login", new Limit(10, Duration.ofMinutes(15)));
        LIMITS.put("/api/auth/activate", new Limit(10, Duration.ofMinutes(15)));
        LIMITS.put("/api/auth/forgot-password", new Limit(5, Duration.ofHours(1)));
        LIMITS.put("/api/auth/reset-password", new Limit(10, Duration.ofMinutes(15)));
    }

    private record Limit(int maxAttempts, Duration window) {}

    private static final class Window {
        final Instant expiresAt;
        final AtomicInteger count = new AtomicInteger();

        Window(Duration duration) {
            this.expiresAt = Instant.now().plus(duration);
        }

        boolean expired() {
            return Instant.now().isAfter(expiresAt);
        }
    }

    private final ObjectMapper objectMapper;
    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        Limit limit = limitFor(request.getRequestURI());
        if (limit == null) {
            filterChain.doFilter(request, response);
            return;
        }

        String key = clientIp(request) + "|" + request.getRequestURI();
        Window window = windows.compute(key, (k, existing) ->
            existing == null || existing.expired() ? new Window(limit.window()) : existing);

        if (window.count.incrementAndGet() > limit.maxAttempts()) {
            log.warn("Rate limit exceeded for {} on {}", clientIp(request), request.getRequestURI());
            reject(response, window);
            return;
        }

        // Opportunistic cleanup — no scheduler needed for a map this small.
        if (windows.size() > 10_000) {
            windows.entrySet().removeIf(e -> e.getValue().expired());
        }

        filterChain.doFilter(request, response);
    }

    private Limit limitFor(String uri) {
        for (Map.Entry<String, Limit> entry : LIMITS.entrySet()) {
            if (uri.startsWith(entry.getKey())) {
                return entry.getValue();
            }
        }
        return null;
    }

    private void reject(HttpServletResponse response, Window window) throws IOException {
        long retryAfter = Math.max(1, Duration.between(Instant.now(), window.expiresAt).toSeconds());

        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setHeader("Retry-After", String.valueOf(retryAfter));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", HttpStatus.TOO_MANY_REQUESTS.value());
        body.put("error", "Too Many Requests");
        body.put("code", "RATE_LIMITED");
        body.put("message", "Too many attempts. Try again in " + retryAfter + " seconds.");

        objectMapper.writeValue(response.getOutputStream(), body);
    }

    /**
     * Behind Azure Container Apps the real client is in X-Forwarded-For. Only the first hop is
     * used, and it is a throttling key rather than an authorization input, so a spoofed value
     * costs the spoofer their own bucket.
     */
    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
