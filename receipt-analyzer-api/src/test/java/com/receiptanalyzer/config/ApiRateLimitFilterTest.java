package com.receiptanalyzer.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import jakarta.servlet.FilterChain;
import tools.jackson.databind.ObjectMapper;

class ApiRateLimitFilterTest {

    @Test
    void limitsAuthenticationRequestsByClientAndAllowsARequestAfterTheWindow() throws Exception {
        AtomicLong clock = new AtomicLong();
        FilterChain chain = mock(FilterChain.class);
        ApiRateLimitFilter filter = new ApiRateLimitFilter(
                mock(ObjectMapper.class),
                1,
                2,
                clock::get);

        filter.doFilter(request("POST", "/v1/auth/login", "192.0.2.10"), new MockHttpServletResponse(), chain);
        MockHttpServletResponse limitedResponse = new MockHttpServletResponse();
        filter.doFilter(request("POST", "/v1/auth/register", "192.0.2.10"), limitedResponse, chain);

        assertEquals(429, limitedResponse.getStatus());
        verify(chain, times(1)).doFilter(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any());

        clock.addAndGet(60_000_000_001L);
        MockHttpServletResponse nextWindowResponse = new MockHttpServletResponse();
        filter.doFilter(request("POST", "/v1/auth/login", "192.0.2.10"), nextWindowResponse, chain);
        assertEquals(200, nextWindowResponse.getStatus());
        verify(chain, times(2)).doFilter(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any());
    }

    @Test
    void limitsAiRequestsWithoutAffectingOtherRoutesOrClients() throws Exception {
        FilterChain chain = mock(FilterChain.class);
        ApiRateLimitFilter filter = new ApiRateLimitFilter(
                mock(ObjectMapper.class),
                5,
                1,
                () -> 100L);
        MockHttpServletResponse limitedResponse = new MockHttpServletResponse();

        filter.doFilter(request("POST", "/v1/ai/analyze", "192.0.2.10"), new MockHttpServletResponse(), chain);
        filter.doFilter(request("POST", "/v1/ai/analyze", "192.0.2.10"), limitedResponse, chain);
        filter.doFilter(request("GET", "/v1/receipts", "192.0.2.10"), new MockHttpServletResponse(), chain);
        filter.doFilter(request("POST", "/v1/ai/analyze", "192.0.2.11"), new MockHttpServletResponse(), chain);

        assertEquals(429, limitedResponse.getStatus());
        verify(chain, times(3)).doFilter(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any());
    }

    private MockHttpServletRequest request(String method, String path, String remoteAddress) {
        MockHttpServletRequest request = new MockHttpServletRequest(method, "/api" + path);
        request.setContextPath("/api");
        request.setServletPath(path);
        request.setRemoteAddr(remoteAddress);
        return request;
    }
}
