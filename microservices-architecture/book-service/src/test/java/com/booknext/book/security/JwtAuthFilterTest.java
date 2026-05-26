package com.booknext.book.security;

import com.booknext.book.util.JwtUtil;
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
    void missingHeaderContinues() throws IOException, ServletException {
        JwtAuthFilter filter = new JwtAuthFilter(jwtUtil);
        AtomicBoolean called = new AtomicBoolean(false);
        filter.doFilter(new MockHttpServletRequest(), new MockHttpServletResponse(), chain(called));
        assertTrue(called.get());
        verifyNoInteractions(jwtUtil);
    }

    @Test
    void invalidToken401() throws IOException, ServletException {
        JwtAuthFilter filter = new JwtAuthFilter(jwtUtil);
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.addHeader("Authorization", "Bearer bad");
        MockHttpServletResponse res = new MockHttpServletResponse();
        AtomicBoolean called = new AtomicBoolean(false);
        when(jwtUtil.isTokenValid("bad")).thenReturn(false);
        filter.doFilter(req, res, chain(called));
        assertFalse(called.get());
        assertEquals(401, res.getStatus());
    }

    @Test
    void validTokenSetsContext() throws IOException, ServletException {
        JwtAuthFilter filter = new JwtAuthFilter(jwtUtil);
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.addHeader("Authorization", "Bearer ok");
        AtomicBoolean called = new AtomicBoolean(false);
        when(jwtUtil.isTokenValid("ok")).thenReturn(true);
        when(jwtUtil.extractEmail("ok")).thenReturn("a@b.com");
        when(jwtUtil.extractRole("ok")).thenReturn("ADMIN");
        filter.doFilter(req, new MockHttpServletResponse(), chain(called));
        assertTrue(called.get());
        assertEquals("a@b.com", SecurityContextHolder.getContext().getAuthentication().getPrincipal());
    }

    private FilterChain chain(AtomicBoolean b) {
        return (q, s) -> b.set(true);
    }
}
