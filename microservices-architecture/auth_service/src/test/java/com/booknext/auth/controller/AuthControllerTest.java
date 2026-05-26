package com.booknext.auth.controller;

import com.booknext.auth.dto.LoginRequest;
import com.booknext.auth.dto.LoginResponse;
import com.booknext.auth.dto.RegisterRequest;
import com.booknext.auth.dto.ResetPasswordRequest;
import com.booknext.auth.service.AuthService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    @InjectMocks
    private AuthController authController;

    @Test
    void registerDelegatesToService() {
        RegisterRequest request = new RegisterRequest();
        when(authService.register(request)).thenReturn("registered");

        String result = authController.register(request);

        assertEquals("registered", result);
        verify(authService).register(request);
    }

    @Test
    void verifyDelegatesToService() {
        when(authService.verifyOtp("user@example.com", "123456")).thenReturn("verified");

        String result = authController.verify("user@example.com", "123456");

        assertEquals("verified", result);
        verify(authService).verifyOtp("user@example.com", "123456");
    }

    @Test
    void resendDelegatesToService() {
        when(authService.resendOtp("user@example.com")).thenReturn("resent");

        String result = authController.resend("user@example.com");

        assertEquals("resent", result);
        verify(authService).resendOtp("user@example.com");
    }

    @Test
    void loginDelegatesToService() {
        LoginRequest request = new LoginRequest();
        LoginResponse response = LoginResponse.builder().token("token").build();
        when(authService.login(request)).thenReturn(response);

        LoginResponse result = authController.login(request);

        assertEquals(response, result);
        verify(authService).login(request);
    }

    @Test
    void forgotDelegatesToService() {
        when(authService.forgotPassword("user@example.com")).thenReturn("otp sent");

        String result = authController.forgot("user@example.com");

        assertEquals("otp sent", result);
        verify(authService).forgotPassword("user@example.com");
    }

    @Test
    void resetDelegatesToService() {
        ResetPasswordRequest request = new ResetPasswordRequest();
        when(authService.resetPassword(request)).thenReturn("reset");

        String result = authController.reset(request);

        assertEquals("reset", result);
        verify(authService).resetPassword(request);
    }

    @Test
    void logoutStripsBearerPrefixBeforeDelegating() {
        when(authService.logout("jwt-token")).thenReturn("logged out");

        String result = authController.logout("Bearer jwt-token");

        assertEquals("logged out", result);
        verify(authService).logout("jwt-token");
    }
}
