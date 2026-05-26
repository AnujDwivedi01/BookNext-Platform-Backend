package com.booknext.auth.security;

import com.booknext.auth.entity.Role;
import com.booknext.auth.entity.User;
import com.booknext.auth.repository.UserRepository;
import com.booknext.auth.util.JwtUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OAuth2SuccessHandlerTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private JwtUtil jwtUtil;

    @Test
    void redirectsExistingOauthUserWithToken() throws Exception {
        OAuth2SuccessHandler handler = new OAuth2SuccessHandler(userRepository, jwtUtil);
        User user = User.builder()
                .userId(7L)
                .email("oauth@example.com")
                .fullName("OAuth User")
                .role(Role.ADMIN)
                .verified(true)
                .build();
        when(userRepository.findByEmail("oauth@example.com")).thenReturn(Optional.of(user));
        when(jwtUtil.generateToken("oauth@example.com", "ADMIN", 7L)).thenReturn("existing-token");

        MockHttpServletResponse response = new MockHttpServletResponse();
        handler.onAuthenticationSuccess(new MockHttpServletRequest(), response, authenticationFor("oauth@example.com", "OAuth User"));

        assertTrue(response.getRedirectedUrl().contains("token=existing-token"));
        assertTrue(response.getRedirectedUrl().contains("userId=7"));
        assertTrue(response.getRedirectedUrl().contains("email=oauth%40example.com"));
        assertTrue(response.getRedirectedUrl().contains("fullName=OAuth+User"));
        assertTrue(response.getRedirectedUrl().contains("role=ADMIN"));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void createsAndRedirectsNewOauthUser() throws Exception {
        OAuth2SuccessHandler handler = new OAuth2SuccessHandler(userRepository, jwtUtil);
        when(userRepository.findByEmail("new-oauth@example.com")).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User saved = invocation.getArgument(0);
            saved.setUserId(42L);
            return saved;
        });
        when(jwtUtil.generateToken("new-oauth@example.com", "USER", 42L)).thenReturn("new-user-token");

        MockHttpServletResponse response = new MockHttpServletResponse();
        handler.onAuthenticationSuccess(new MockHttpServletRequest(), response,
                authenticationFor("new-oauth@example.com", null));

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User savedUser = userCaptor.getValue();
        assertTrue(savedUser.isVerified());
        assertTrue(response.getRedirectedUrl().contains("token=new-user-token"));
        assertTrue(response.getRedirectedUrl().contains("userId=42"));
        assertTrue(response.getRedirectedUrl().contains("fullName="));
        assertTrue(response.getRedirectedUrl().contains("role=USER"));
    }

    private Authentication authenticationFor(String email, String name) {
        Map<String, Object> attributes = new LinkedHashMap<>();
        attributes.put("email", email);
        attributes.put("name", name);
        OAuth2User principal = new DefaultOAuth2User(
                List.of(new SimpleGrantedAuthority("ROLE_USER")),
                attributes,
                "email"
        );
        return new TestingAuthenticationToken(principal, null);
    }
}
