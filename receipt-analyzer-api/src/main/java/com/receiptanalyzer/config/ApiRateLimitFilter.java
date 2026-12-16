package com.receiptanalyzer.config;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongSupplier;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

import com.receiptanalyzer.shared.response.ApiResponse;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.ObjectMapper;

final class ApiRateLimitFilter extends OncePerRequestFilter {

    private static final long WINDOW_NANOS = 60_000_000_000L;
    private static final int MAX_TRACKED_CLIENTS = 10_000;
    private static final String LIMIT_MESSAGE = "Demasiadas solicitudes. Intenta nuevamente en un minuto.";

    private final ObjectMapper objectMapper;
    private final int authLimitPerMinute;
    private final int aiLimitPerMinute;
    private final boolean requireHttps;
    private final LongSupplier nanoTime;
    private final ConcurrentHashMap<String, RequestWindow> windows = new ConcurrentHashMap<>();
    private final AtomicLong requestCount = new AtomicLong();

    ApiRateLimitFilter(
            ObjectMapper objectMapper,
            int authLimitPerMinute,
            int aiLimitPerMinute) {
        this(objectMapper, authLimitPerMinute, aiLimitPerMinute, false, System::nanoTime);
    }

    ApiRateLimitFilter(
            ObjectMapper objectMapper,
            int authLimitPerMinute,
            int aiLimitPerMinute,
            LongSupplier nanoTime) {
        this(objectMapper, authLimitPerMinute, aiLimitPerMinute, false, nanoTime);
    }

    ApiRateLimitFilter(
            ObjectMapper objectMapper,
            int authLimitPerMinute,
            int aiLimitPerMinute,
            boolean requireHttps,
            LongSupplier nanoTime) {
        if (authLimitPerMinute < 1 || aiLimitPerMinute < 1) {
            throw new IllegalArgumentException("API rate limits must be positive.");
        }
        this.objectMapper = objectMapper;
        this.authLimitPerMinute = authLimitPerMinute;
        this.aiLimitPerMinute = aiLimitPerMinute;
        this.requireHttps = requireHttps;
        this.nanoTime = nanoTime;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (requireHttps && !"/health".equals(path) && !request.isSecure()) {
            rejectInsecureRequest(response);
            return;
        }

        String scope = limitedScope(request);
        if (scope == null) {
            filterChain.doFilter(request, response);
            return;
        }

        String clientKey = scope + ":" + request.getRemoteAddr();
        long now = nanoTime.getAsLong();
        RequestWindow window = windows.get(clientKey);
        if (window == null && windows.size() >= MAX_TRACKED_CLIENTS) {
            removeExpiredWindows(now);
            if (windows.size() >= MAX_TRACKED_CLIENTS) {
                reject(response);
                return;
            }
        }

        window = windows.computeIfAbsent(clientKey, ignored -> new RequestWindow(now));
        int limit = "auth".equals(scope) ? authLimitPerMinute : aiLimitPerMinute;
        if (!window.tryAcquire(now, limit)) {
            reject(response);
            return;
        }

        if (requestCount.incrementAndGet() % 256 == 0) {
            removeExpiredWindows(now);
        }
        filterChain.doFilter(request, response);
    }

    private String limitedScope(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if ("POST".equals(request.getMethod())
                && ("/v1/auth/login".equals(path)
                        || "/v1/auth/register".equals(path)
                        || "/v1/auth/verify-email".equals(path)
                        || "/v1/auth/forgot-password".equals(path)
                        || "/v1/auth/reset-password".equals(path))) {
            return "auth";
        }
        if (path.startsWith("/v1/ai/")) {
            return "ai";
        }
        return null;
    }

    private void removeExpiredWindows(long now) {
        windows.entrySet().removeIf(entry -> entry.getValue().isExpired(now));
    }

    private void reject(HttpServletResponse response) throws IOException {
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(
                response.getOutputStream(),
                ApiResponse.error(HttpStatus.TOO_MANY_REQUESTS, LIMIT_MESSAGE, Map.of()));
    }

    private void rejectInsecureRequest(HttpServletResponse response) throws IOException {
        response.setStatus(HttpStatus.BAD_REQUEST.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(
                response.getOutputStream(),
                ApiResponse.error(
                        HttpStatus.BAD_REQUEST,
                        "HTTPS is required.",
                        Map.of()));
    }

    private static final class RequestWindow {
        private long startedAt;
        private int requestCount;

        private RequestWindow(long now) {
            startedAt = now;
        }

        private synchronized boolean tryAcquire(long now, int limit) {
            if (now - startedAt >= WINDOW_NANOS) {
                startedAt = now;
                requestCount = 0;
            }
            return ++requestCount <= limit;
        }

        private synchronized boolean isExpired(long now) {
            return now - startedAt >= WINDOW_NANOS;
        }
    }
}
