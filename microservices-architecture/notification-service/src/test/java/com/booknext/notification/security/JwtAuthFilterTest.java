package com.booknext.notification.security;

import com.booknext.notification.util.JwtUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtAuthFilterTest {

    @Mock
    private JwtUtil jwtUtil;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void actuatorSkipped() throws IOException, ServletException {
        JwtAuthFilter filter = new JwtAuthFilter(jwtUtil);
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.setRequestURI("/actuator/health");
        AtomicBoolean b = new AtomicBoolean(false);
        filter.doFilter(req, new MockHttpServletResponse(), chain(b));
        assertTrue(b.get());
        verifyNoInteractions(jwtUtil);
    }

    @Test
    void invalidToken401() throws IOException, ServletException {
        JwtAuthFilter filter = new JwtAuthFilter(jwtUtil);
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.setRequestURI("/notifications/me");
        req.addHeader("Authorization", "Bearer bad");
        MockHttpServletResponse res = new MockHttpServletResponse();
        AtomicBoolean b = new AtomicBoolean(false);
        when(jwtUtil.isTokenValid("bad")).thenReturn(false);
        filter.doFilter(req, res, chain(b));
        assertFalse(b.get());
        assertEquals(401, res.getStatus());
    }

    @Test
    void validToken() throws IOException, ServletException {
        JwtAuthFilter filter = new JwtAuthFilter(jwtUtil);
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.setRequestURI("/notifications/me");
        req.addHeader("Authorization", "Bearer ok");
        AtomicBoolean b = new AtomicBoolean(false);
        when(jwtUtil.isTokenValid("ok")).thenReturn(true);
        when(jwtUtil.extractEmail("ok")).thenReturn("n@n.com");
        when(jwtUtil.extractRole("ok")).thenReturn("USER");
        filter.doFilter(req, new MockHttpServletResponse(), chain(b));
        assertTrue(b.get());
        assertEquals("n@n.com", SecurityContextHolder.getContext().getAuthentication().getPrincipal());
    }

    private FilterChain chain(AtomicBoolean b) {
        return (q, s) -> b.set(true);
    }
}
