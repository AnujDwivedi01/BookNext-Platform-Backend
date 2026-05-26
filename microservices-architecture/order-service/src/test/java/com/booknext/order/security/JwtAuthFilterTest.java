package com.booknext.order.security;

import com.booknext.order.util.JwtUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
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
    void optionsPassesThrough() throws IOException, ServletException {
        JwtAuthFilter filter = new JwtAuthFilter(jwtUtil);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod("OPTIONS");
        AtomicBoolean called = new AtomicBoolean(false);
        filter.doFilter(request, new MockHttpServletResponse(), trackingChain(called));
        assertTrue(called.get());
        verifyNoInteractions(jwtUtil);
    }

    @Test
    void missingHeaderContinuesWithoutAuth() throws IOException, ServletException {
        JwtAuthFilter filter = new JwtAuthFilter(jwtUtil);
        MockHttpServletRequest request = new MockHttpServletRequest();
        AtomicBoolean called = new AtomicBoolean(false);
        filter.doFilter(request, new MockHttpServletResponse(), trackingChain(called));
        assertTrue(called.get());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(jwtUtil);
    }

    @Test
    void invalidTokenReturns401() throws IOException, ServletException {
        JwtAuthFilter filter = new JwtAuthFilter(jwtUtil);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer bad");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean called = new AtomicBoolean(false);
        when(jwtUtil.isTokenValid("bad")).thenReturn(false);

        filter.doFilter(request, response, trackingChain(called));

        assertFalse(called.get());
        assertEquals(401, response.getStatus());
    }

    @Test
    void validTokenSetsAuthentication() throws IOException, ServletException {
        JwtAuthFilter filter = new JwtAuthFilter(jwtUtil);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer good");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean called = new AtomicBoolean(false);
        when(jwtUtil.isTokenValid("good")).thenReturn(true);
        when(jwtUtil.extractEmail("good")).thenReturn("o@x.com");
        when(jwtUtil.extractRole("good")).thenReturn("ADMIN");

        filter.doFilter(request, response, trackingChain(called));

        assertTrue(called.get());
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(auth);
        assertEquals("o@x.com", auth.getPrincipal());
        assertEquals("ROLE_ADMIN", auth.getAuthorities().iterator().next().getAuthority());
    }

    private FilterChain trackingChain(AtomicBoolean chainCalled) {
        return (request, response) -> chainCalled.set(true);
    }
}
