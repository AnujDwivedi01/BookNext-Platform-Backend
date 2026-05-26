package com.booknext.auth.security;

import com.booknext.auth.entity.BlacklistedToken;
import com.booknext.auth.repository.BlacklistedTokenRepository;
import com.booknext.auth.util.JwtUtil;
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
import java.util.Optional;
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

    @Mock
    private BlacklistedTokenRepository blacklistedTokenRepository;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void bypassesAuthEndpoints() throws IOException, ServletException {
        JwtAuthFilter filter = new JwtAuthFilter(jwtUtil, blacklistedTokenRepository);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setServletPath("/auth/login");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean chainCalled = new AtomicBoolean(false);

        filter.doFilter(request, response, trackingChain(chainCalled));

        assertTrue(chainCalled.get());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(jwtUtil, blacklistedTokenRepository);
    }

    @Test
    void bypassesOauthAndLoginEndpoints() throws IOException, ServletException {
        JwtAuthFilter filter = new JwtAuthFilter(jwtUtil, blacklistedTokenRepository);
        MockHttpServletResponse response = new MockHttpServletResponse();

        MockHttpServletRequest oauthRequest = new MockHttpServletRequest();
        oauthRequest.setServletPath("/oauth2/authorization/google");
        AtomicBoolean oauthChainCalled = new AtomicBoolean(false);
        filter.doFilter(oauthRequest, response, trackingChain(oauthChainCalled));
        assertTrue(oauthChainCalled.get());

        MockHttpServletRequest loginRequest = new MockHttpServletRequest();
        loginRequest.setServletPath("/login/oauth2/code/google");
        AtomicBoolean loginChainCalled = new AtomicBoolean(false);
        filter.doFilter(loginRequest, new MockHttpServletResponse(), trackingChain(loginChainCalled));
        assertTrue(loginChainCalled.get());
    }

    @Test
    void skipsWhenAuthorizationHeaderIsMissing() throws IOException, ServletException {
        JwtAuthFilter filter = new JwtAuthFilter(jwtUtil, blacklistedTokenRepository);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setServletPath("/user/test");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean chainCalled = new AtomicBoolean(false);

        filter.doFilter(request, response, trackingChain(chainCalled));

        assertTrue(chainCalled.get());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(jwtUtil, blacklistedTokenRepository);
    }

    @Test
    void rejectsBlacklistedTokens() throws IOException, ServletException {
        JwtAuthFilter filter = new JwtAuthFilter(jwtUtil, blacklistedTokenRepository);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setServletPath("/user/test");
        request.addHeader("Authorization", "Bearer blocked-token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean chainCalled = new AtomicBoolean(false);
        when(blacklistedTokenRepository.findByToken("blocked-token"))
                .thenReturn(Optional.of(BlacklistedToken.builder().id(1L).token("blocked-token").build()));

        filter.doFilter(request, response, trackingChain(chainCalled));

        assertFalse(chainCalled.get());
        assertEquals(401, response.getStatus());
        assertEquals("Token is blacklisted", response.getContentAsString());
    }

    @Test
    void rejectsInvalidTokens() throws IOException, ServletException {
        JwtAuthFilter filter = new JwtAuthFilter(jwtUtil, blacklistedTokenRepository);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setServletPath("/user/test");
        request.addHeader("Authorization", "Bearer bad-token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean chainCalled = new AtomicBoolean(false);

        when(blacklistedTokenRepository.findByToken("bad-token")).thenReturn(Optional.empty());
        when(jwtUtil.extractEmail("bad-token")).thenThrow(new RuntimeException("bad token"));

        filter.doFilter(request, response, trackingChain(chainCalled));

        assertFalse(chainCalled.get());
        assertEquals(401, response.getStatus());
        assertEquals("Invalid token", response.getContentAsString());
    }

    @Test
    void authenticatesValidBearerToken() throws IOException, ServletException {
        JwtAuthFilter filter = new JwtAuthFilter(jwtUtil, blacklistedTokenRepository);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setServletPath("/user/test");
        request.addHeader("Authorization", "Bearer good-token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean chainCalled = new AtomicBoolean(false);

        when(blacklistedTokenRepository.findByToken("good-token")).thenReturn(Optional.empty());
        when(jwtUtil.extractEmail("good-token")).thenReturn("auth@example.com");
        when(jwtUtil.extractRole("good-token")).thenReturn("USER");

        filter.doFilter(request, response, trackingChain(chainCalled));

        assertTrue(chainCalled.get());
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(authentication);
        assertEquals("auth@example.com", authentication.getPrincipal());
        assertEquals("ROLE_USER", authentication.getAuthorities().iterator().next().getAuthority());
    }

    private FilterChain trackingChain(AtomicBoolean chainCalled) {
        return (request, response) -> chainCalled.set(true);
    }
}
