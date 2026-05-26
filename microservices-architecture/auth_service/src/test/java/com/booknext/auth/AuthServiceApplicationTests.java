package com.booknext.auth;

import com.booknext.auth.dto.ResetPasswordRequest;
import com.booknext.auth.entity.Role;
import com.booknext.auth.entity.User;
import com.booknext.auth.repository.BlacklistedTokenRepository;
import com.booknext.auth.repository.UserRepository;
import com.booknext.auth.service.EmailService;
import com.booknext.auth.service.impl.AuthServiceImpl;
import com.booknext.auth.util.JwtUtil;
import com.booknext.auth.util.OtpUtil;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Additional edge-case unit tests for AuthServiceImpl covering state
 * combinations NOT present in AuthServiceImplTest:
 * - Re-verifying an already-verified user
 * - Forgot-password OTP for an unverified user
 * - Resend-OTP for a verified user
 * - OTP field state after a successful password reset
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("AuthServiceImpl — Edge-Case Tests")
class AuthServiceApplicationTests {

    private static final String ACTIVE_EMAIL   = "active@example.com";
    private static final String RESET_EMAIL    = "reset@example.com";
    private static final String VERIFIED_EMAIL = "verified@example.com";
    private static final String UNVERIFIED_EMAIL = "unverified@example.com";
    private static final String OTP_RESENT_MSG = "OTP resent successfully";
    private static final String FORGOT_MSG     = "OTP sent for password reset";
    private static final String VERIFY_MSG     = "Account verified successfully";
    private static final String RESET_MSG      = "Password reset successful";

    @InjectMocks private AuthServiceImpl authService;

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtUtil jwtUtil;
    @Mock private OtpUtil otpUtil;
    @Mock private EmailService emailService;
    @Mock private BlacklistedTokenRepository blacklistedTokenRepository;

    // ── Helper ──────────────────────────────────────────────────────────────

    private User buildUser(String email, boolean verified, String otp, LocalDateTime expiry) {
        return User.builder()
                .userId(99L)
                .email(email)
                .role(Role.USER)
                .verified(verified)
                .otp(otp)
                .otpExpiry(expiry)
                .build();
    }

    // ── Tests ────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("verifyOtp — re-verifying an already-verified user still succeeds")
    void verifyOtp_alreadyVerifiedUser_stillSucceeds() {
        User user = buildUser(VERIFIED_EMAIL, true, "777777",
                LocalDateTime.now().plusMinutes(5));
        when(userRepository.findByEmail(VERIFIED_EMAIL)).thenReturn(Optional.of(user));

        String result = authService.verifyOtp(VERIFIED_EMAIL, "777777");

        assertEquals(VERIFY_MSG, result);
        verify(userRepository).save(user);
    }

    @Test
    @DisplayName("forgotPassword — unverified user can still receive a password-reset OTP")
    void forgotPassword_unverifiedUser_otpSent() {
        User user = buildUser(UNVERIFIED_EMAIL, false, null, null);
        when(userRepository.findByEmail(UNVERIFIED_EMAIL)).thenReturn(Optional.of(user));
        when(otpUtil.generateOtp()).thenReturn("888888");

        String result = authService.forgotPassword(UNVERIFIED_EMAIL);

        assertEquals(FORGOT_MSG, result);
        assertEquals("888888", user.getOtp());
        assertNotNull(user.getOtpExpiry());
        verify(emailService).sendOtpEmail(UNVERIFIED_EMAIL, "888888");
    }

    @Test
    @DisplayName("resendOtp — verified user with an expired OTP receives a fresh OTP")
    void resendOtp_verifiedUserWithExpiredOtp_newOtpSent() {
        User user = buildUser(ACTIVE_EMAIL, true, "oldOtp",
                LocalDateTime.now().minusMinutes(10));
        when(userRepository.findByEmail(ACTIVE_EMAIL)).thenReturn(Optional.of(user));
        when(otpUtil.generateOtp()).thenReturn("999000");

        String result = authService.resendOtp(ACTIVE_EMAIL);

        assertEquals(OTP_RESENT_MSG, result);
        assertEquals("999000", user.getOtp());
        verify(userRepository).save(user);
        verify(emailService).sendOtpEmail(ACTIVE_EMAIL, "999000");
    }

    @Test
    @DisplayName("resetPassword — OTP is cleared (set to null) after successful reset")
    void resetPassword_otpIsNullAfterSuccess() {
        User user = buildUser(RESET_EMAIL, true, "123123",
                LocalDateTime.now().plusMinutes(3));
        when(userRepository.findByEmail(RESET_EMAIL)).thenReturn(Optional.of(user));
        when(passwordEncoder.encode("Fresh@Pass1")).thenReturn("freshEncoded");

        ResetPasswordRequest req = new ResetPasswordRequest();
        req.setEmail(RESET_EMAIL);
        req.setOtp("123123");
        req.setNewPassword("Fresh@Pass1");

        String result = authService.resetPassword(req);

        assertEquals(RESET_MSG, result);
        assertEquals("freshEncoded", user.getPassword());
        assertNull(user.getOtp());
    }
}
