package com.assignment.orderprocessing.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.PrintWriter;
import java.io.StringWriter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@TestPropertySource(properties = "app.rate-limit.enabled=true")
class RateLimitFilterTest {

    @Autowired
    private RateLimitFilter filter;

    @Test
    void allowsRequestsWithinLimit() throws Exception {
        HttpServletRequest request = new MockHttpServletRequest();
        HttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);
        verify(chain, times(1)).doFilter(request, response);
    }

    @Test
    void blocksRequestsExceedingLimit() throws Exception {
        HttpServletRequest request = new MockHttpServletRequest();
        FilterChain chain = mock(FilterChain.class);

        // Consume all tokens (limit is 100)
        for (int i = 0; i < 100; i++) {
            filter.doFilter(request, new MockHttpServletResponse(), chain);
        }

        MockHttpServletResponse blockedResponse = new MockHttpServletResponse();
        filter.doFilter(request, blockedResponse, chain);

        assertEquals(429, blockedResponse.getStatus());
        assertEquals("application/json", blockedResponse.getContentType());
        String body = blockedResponse.getContentAsString();
        org.junit.jupiter.api.Assertions.assertTrue(body.contains("RATE_LIMIT_EXCEEDED"));
        org.junit.jupiter.api.Assertions.assertTrue(body.contains("Too many requests"));
    }
}
