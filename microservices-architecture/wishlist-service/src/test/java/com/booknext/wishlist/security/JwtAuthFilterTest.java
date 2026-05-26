package com.booknext.wishlist.security;

import com.booknext.wishlist.util.JwtUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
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
    void bypassesActuatorAndMissingHeader() throws IOException, ServletException {
        JwtAuthFilter filter = new JwtAuthFilter(jwtUtil);

        MockHttpServletRequest actuatorRequest = new MockHttpServletRequest();
        actuatorRequest.setRequestURI("/actuator/health");
        MockHttpServletResponse actuatorResponse = new MockHttpServletResponse();
        AtomicBoolean actuatorChainCalled = new AtomicBoolean(false);
        filter.doFilter(actuatorRequest, actuatorResponse, trackingChain(actuatorChainCalled));
        assertTrue(actuatorChainCalled.get());

        MockHttpServletRequest missingHeaderRequest = new MockHttpServletRequest();
        missingHeaderRequest.setRequestURI("/wishlist/me");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean chainCalled = new AtomicBoolean(false);
        filter.doFilter(missingHeaderRequest, response, trackingChain(chainCalled));

        assertTrue(chainCalled.get());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(jwtUtil);
    }

    @Test
    void rejectsInvalidTokens() throws IOException, ServletException {
        JwtAuthFilter filter = new JwtAuthFilter(jwtUtil);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/wishlist/me");
        request.addHeader("Authorization", "Bearer bad-token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean chainCalled = new AtomicBoolean(false);

        when(jwtUtil.isTokenValid("bad-token")).thenReturn(false);

        filter.doFilter(request, response, trackingChain(chainCalled));

        assertFalse(chainCalled.get());
        assertEquals(401, response.getStatus());
        assertEquals("{\"error\": \"Invalid or expired token\"}", response.getContentAsString());
    }

    @Test
    void authenticatesValidBearerToken() throws IOException, ServletException {
        JwtAuthFilter filter = new JwtAuthFilter(jwtUtil);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/wishlist/me");
        request.addHeader("Authorization", "Bearer good-token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean chainCalled = new AtomicBoolean(false);

        when(jwtUtil.isTokenValid("good-token")).thenReturn(true);
        when(jwtUtil.extractEmail("good-token")).thenReturn("wishlist@example.com");
        when(jwtUtil.extractRole("good-token")).thenReturn("ADMIN");

        filter.doFilter(request, response, trackingChain(chainCalled));

        assertTrue(chainCalled.get());
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(authentication);
        assertEquals("wishlist@example.com", authentication.getPrincipal());
        assertEquals("ROLE_ADMIN", authentication.getAuthorities().iterator().next().getAuthority());
    }

    private FilterChain trackingChain(AtomicBoolean chainCalled) {
        return (request, response) -> chainCalled.set(true);
    }
}
