package com.booknext.auth;

import com.booknext.auth.dto.*;
import com.booknext.auth.entity.*;
import com.booknext.auth.repository.*;
import com.booknext.auth.service.EmailService;
import com.booknext.auth.service.impl.AuthServiceImpl;
import com.booknext.auth.util.JwtUtil;
import com.booknext.auth.util.OtpUtil;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for AuthServiceImpl.
 *
 * Every public method is covered with:
 * - Happy-path (success) scenario
 * - All exception / failure branches
 *
 * No Spring context is loaded — pure Mockito unit tests.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("AuthServiceImpl — Unit Tests")
class AuthServiceImplTest {

    // ── String constants (SonarQube S1192 — avoid duplicate literals) ─────────

    private static final String ANUJ_EMAIL        = "anuj@example.com";
    private static final String NEW_EMAIL         = "new@example.com";
    private static final String ADMIN_EMAIL       = "admin@example.com";
    private static final String GHOST_EMAIL       = "ghost@example.com";
    private static final String NOBODY_EMAIL      = "nobody@example.com";
    private static final String ENCODED_PASS      = "encoded$Pass1";
    private static final String STRONG_PASS       = "Strong@Pass1";
    private static final String ERR_USER_NOT_FOUND   = "User not found";
    private static final String ERR_INVALID_OTP      = "Invalid or expired OTP";
    private static final String MSG_OTP_SENT         = "OTP sent to email";
    private static final String MSG_VERIFIED         = "Account verified successfully";
    private static final String MSG_OTP_RESENT       = "OTP resent successfully";
    private static final String MSG_FORGOT           = "OTP sent for password reset";
    private static final String MSG_RESET_SUCCESS    = "Password reset successful";
    private static final String MSG_LOGOUT           = "Logged out successfully";
    private static final String MSG_USER_EXISTS      = "User already exists";
    private static final String MSG_NOT_VERIFIED     = "Please verify your account first";
    private static final String MSG_INVALID_PASSWORD = "Invalid password";

    // ── System Under Test ──────────────────────────────────────────────────────
    @InjectMocks
    private AuthServiceImpl authService;

    // ── Mocks ─────────────────────────────────────────────────────────────────
    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtUtil jwtUtil;
    @Mock private OtpUtil otpUtil;
    @Mock private EmailService emailService;
    @Mock private BlacklistedTokenRepository blacklistedTokenRepository;

    // ── Reusable test data ────────────────────────────────────────────────────

    /** A fully verified user ready to log in. */
    private User verifiedUser() {
        return User.builder()
                .userId(1L)
                .fullName("Anuj Dwivedi")
                .email(ANUJ_EMAIL)
                .password(ENCODED_PASS)
                .role(Role.USER)
                .verified(true)
                .otp(null)
                .otpExpiry(null)
                .build();
    }

    /** An unverified user who just registered. */
    private User unverifiedUser(String otp, LocalDateTime otpExpiry) {
        return User.builder()
                .userId(2L)
                .fullName("New User")
                .email(NEW_EMAIL)
                .password(ENCODED_PASS)
                .role(Role.USER)
                .verified(false)
                .otp(otp)
                .otpExpiry(otpExpiry)
                .build();
    }

    private RegisterRequest registerRequest(String email) {
        RegisterRequest r = new RegisterRequest();
        r.setFullName("Anuj Dwivedi");
        r.setEmail(email);
        r.setPassword(STRONG_PASS);
        return r;
    }

    private LoginRequest loginRequest(String email, String password) {
        LoginRequest r = new LoginRequest();
        r.setEmail(email);
        r.setPassword(password);
        return r;
    }

    private ResetPasswordRequest resetRequest(String email, String otp, String newPass) {
        ResetPasswordRequest r = new ResetPasswordRequest();
        r.setEmail(email);
        r.setOtp(otp);
        r.setNewPassword(newPass);
        return r;
    }

    // ═════════════════════════════════════════════════════════════════════════
    // 1. REGISTER
    // ═════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("register()")
    class RegisterTests {

        @Test
        @DisplayName("Success - new USER is saved and OTP email is sent")
        void register_success_user() {
            RegisterRequest req = registerRequest(ANUJ_EMAIL);

            when(userRepository.findByEmail(ANUJ_EMAIL)).thenReturn(Optional.empty());
            when(passwordEncoder.encode(STRONG_PASS)).thenReturn(ENCODED_PASS);
            when(otpUtil.generateOtp()).thenReturn("654321");

            String result = authService.register(req);

            assertEquals(MSG_OTP_SENT, result);

            ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
            verify(userRepository).save(captor.capture());
            User saved = captor.getValue();
            assertEquals(ANUJ_EMAIL, saved.getEmail());
            assertEquals(ENCODED_PASS, saved.getPassword());
            assertEquals(Role.USER, saved.getRole());
            assertFalse(saved.isVerified());
            assertEquals("654321", saved.getOtp());
            assertNotNull(saved.getOtpExpiry());

            verify(emailService).sendOtpEmail(ANUJ_EMAIL, "654321");
        }







        @Test
        @DisplayName("Fail - email already registered throws RuntimeException")
        void register_emailAlreadyExists_throwsException() {
            RegisterRequest req = registerRequest(ANUJ_EMAIL);

            when(userRepository.findByEmail(ANUJ_EMAIL))
                    .thenReturn(Optional.of(verifiedUser()));

            RuntimeException ex = assertThrows(RuntimeException.class,
                    () -> authService.register(req));

            assertEquals(MSG_USER_EXISTS, ex.getMessage());
            verify(userRepository, never()).save(any());
            verify(emailService, never()).sendOtpEmail(any(), any());
        }
    }

    // ═════════════════════════════════════════════════════════════════════════
    // 2. VERIFY OTP
    // ═════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("verifyOtp()")
    class VerifyOtpTests {

        @Test
        @DisplayName("Success - user is marked verified and OTP cleared")
        void verifyOtp_success() {
            User u = unverifiedUser("123456", LocalDateTime.now().plusMinutes(5));

            when(userRepository.findByEmail(NEW_EMAIL)).thenReturn(Optional.of(u));

            String result = authService.verifyOtp(NEW_EMAIL, "123456");

            assertEquals(MSG_VERIFIED, result);
            assertTrue(u.isVerified());
            assertNull(u.getOtp());
            verify(userRepository).save(u);
        }

        @Test
        @DisplayName("Fail - user not found throws RuntimeException")
        void verifyOtp_userNotFound() {
            when(userRepository.findByEmail(GHOST_EMAIL)).thenReturn(Optional.empty());

            RuntimeException ex = assertThrows(RuntimeException.class,
                    () -> authService.verifyOtp(GHOST_EMAIL, "123456"));

            assertEquals(ERR_USER_NOT_FOUND, ex.getMessage());
        }

        @Test
        @DisplayName("Fail - wrong OTP throws RuntimeException")
        void verifyOtp_wrongOtp() {
            User u = unverifiedUser("123456", LocalDateTime.now().plusMinutes(5));

            when(userRepository.findByEmail(NEW_EMAIL)).thenReturn(Optional.of(u));

            RuntimeException ex = assertThrows(RuntimeException.class,
                    () -> authService.verifyOtp(NEW_EMAIL, "999999"));

            assertEquals(ERR_INVALID_OTP, ex.getMessage());
            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("Fail - expired OTP throws RuntimeException")
        void verifyOtp_expiredOtp() {
            User u = unverifiedUser("123456", LocalDateTime.now().minusMinutes(1));

            when(userRepository.findByEmail(NEW_EMAIL)).thenReturn(Optional.of(u));

            RuntimeException ex = assertThrows(RuntimeException.class,
                    () -> authService.verifyOtp(NEW_EMAIL, "123456"));

            assertEquals(ERR_INVALID_OTP, ex.getMessage());
        }

        @Test
        @DisplayName("Fail - null OTP on user throws RuntimeException")
        void verifyOtp_nullOtpOnUser() {
            User u = unverifiedUser(null, LocalDateTime.now().plusMinutes(5));

            when(userRepository.findByEmail(NEW_EMAIL)).thenReturn(Optional.of(u));

            RuntimeException ex = assertThrows(RuntimeException.class,
                    () -> authService.verifyOtp(NEW_EMAIL, "123456"));

            assertEquals(ERR_INVALID_OTP, ex.getMessage());
        }
    }

    // ═════════════════════════════════════════════════════════════════════════
    // 3. RESEND OTP
    // ═════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("resendOtp()")
    class ResendOtpTests {

        @Test
        @DisplayName("Success - new OTP is generated, saved and emailed")
        void resendOtp_success() {
            User u = unverifiedUser("oldOtp", LocalDateTime.now().plusMinutes(1));

            when(userRepository.findByEmail(NEW_EMAIL)).thenReturn(Optional.of(u));
            when(otpUtil.generateOtp()).thenReturn("789012");

            String result = authService.resendOtp(NEW_EMAIL);

            assertEquals(MSG_OTP_RESENT, result);
            assertEquals("789012", u.getOtp());
            assertNotNull(u.getOtpExpiry());
            verify(userRepository).save(u);
            verify(emailService).sendOtpEmail(NEW_EMAIL, "789012");
        }

        @Test
        @DisplayName("Fail - user not found throws RuntimeException")
        void resendOtp_userNotFound() {
            when(userRepository.findByEmail(NOBODY_EMAIL)).thenReturn(Optional.empty());

            RuntimeException ex = assertThrows(RuntimeException.class,
                    () -> authService.resendOtp(NOBODY_EMAIL));

            assertEquals(ERR_USER_NOT_FOUND, ex.getMessage());
            verify(emailService, never()).sendOtpEmail(any(), any());
        }
    }

    // ═════════════════════════════════════════════════════════════════════════
    // 4. LOGIN
    // ═════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("login()")
    class LoginTests {

        @Test
        @DisplayName("Success - returns LoginResponse with token and user details")
        void login_success() {
            User u = verifiedUser(); // userId=1, role=USER
            LoginRequest req = loginRequest(ANUJ_EMAIL, STRONG_PASS);

            when(userRepository.findByEmail(ANUJ_EMAIL)).thenReturn(Optional.of(u));
            when(passwordEncoder.matches(STRONG_PASS, ENCODED_PASS)).thenReturn(true);
            when(jwtUtil.generateToken(ANUJ_EMAIL, "USER", 1L)).thenReturn("jwt.token.here");

            LoginResponse result = authService.login(req);

            assertNotNull(result);
            assertEquals("jwt.token.here", result.getToken());
            assertEquals(1L, result.getUserId());
            assertEquals(ANUJ_EMAIL, result.getEmail());
            assertEquals("Anuj Dwivedi", result.getFullName());
            assertEquals("USER", result.getRole());
        }

        @Test
        @DisplayName("Fail - user not found throws RuntimeException")
        void login_userNotFound() {
            when(userRepository.findByEmail(GHOST_EMAIL)).thenReturn(Optional.empty());

            RuntimeException ex = assertThrows(RuntimeException.class,
                    () -> authService.login(loginRequest(GHOST_EMAIL, "pass")));

            assertEquals(ERR_USER_NOT_FOUND, ex.getMessage());
        }

        @Test
        @DisplayName("Fail - unverified account throws RuntimeException")
        void login_accountNotVerified() {
            User u = unverifiedUser("123456", LocalDateTime.now().plusMinutes(5));
            when(userRepository.findByEmail(NEW_EMAIL)).thenReturn(Optional.of(u));

            RuntimeException ex = assertThrows(RuntimeException.class,
                    () -> authService.login(loginRequest(NEW_EMAIL, STRONG_PASS)));

            assertEquals(MSG_NOT_VERIFIED, ex.getMessage());
            // Use anyLong() for Long param (SonarQube S6073 — consistent matchers)
            verify(jwtUtil, never()).generateToken(any(), any(), anyLong());
        }

        @Test
        @DisplayName("Fail - wrong password throws RuntimeException")
        void login_wrongPassword() {
            User u = verifiedUser();
            when(userRepository.findByEmail(ANUJ_EMAIL)).thenReturn(Optional.of(u));
            when(passwordEncoder.matches("wrongPass", ENCODED_PASS)).thenReturn(false);

            RuntimeException ex = assertThrows(RuntimeException.class,
                    () -> authService.login(loginRequest(ANUJ_EMAIL, "wrongPass")));

            assertEquals(MSG_INVALID_PASSWORD, ex.getMessage());
            // Use anyLong() for Long param (SonarQube S6073 — consistent matchers)
            verify(jwtUtil, never()).generateToken(any(), any(), anyLong());
        }
    }

    // ═════════════════════════════════════════════════════════════════════════
    // 5. FORGOT PASSWORD
    // ═════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("forgotPassword()")
    class ForgotPasswordTests {

        @Test
        @DisplayName("Success - OTP generated, saved and emailed")
        void forgotPassword_success() {
            User u = verifiedUser();

            when(userRepository.findByEmail(ANUJ_EMAIL)).thenReturn(Optional.of(u));
            when(otpUtil.generateOtp()).thenReturn("987654");

            String result = authService.forgotPassword(ANUJ_EMAIL);

            assertEquals(MSG_FORGOT, result);
            assertEquals("987654", u.getOtp());
            assertNotNull(u.getOtpExpiry());
            verify(userRepository).save(u);
            verify(emailService).sendOtpEmail(ANUJ_EMAIL, "987654");
        }

        @Test
        @DisplayName("Fail - user not found throws RuntimeException")
        void forgotPassword_userNotFound() {
            when(userRepository.findByEmail(GHOST_EMAIL)).thenReturn(Optional.empty());

            RuntimeException ex = assertThrows(RuntimeException.class,
                    () -> authService.forgotPassword(GHOST_EMAIL));

            assertEquals(ERR_USER_NOT_FOUND, ex.getMessage());
            verify(emailService, never()).sendOtpEmail(any(), any());
        }
    }

    // ═════════════════════════════════════════════════════════════════════════
    // 6. RESET PASSWORD
    // ═════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("resetPassword()")
    class ResetPasswordTests {

        @Test
        @DisplayName("Success - password is updated and OTP cleared")
        void resetPassword_success() {
            User u = verifiedUser();
            u.setOtp("555555");
            u.setOtpExpiry(LocalDateTime.now().plusMinutes(5));

            when(userRepository.findByEmail(ANUJ_EMAIL)).thenReturn(Optional.of(u));
            when(passwordEncoder.encode("NewStrong@1")).thenReturn("newEncoded$Pass");

            ResetPasswordRequest req = resetRequest(ANUJ_EMAIL, "555555", "NewStrong@1");
            String result = authService.resetPassword(req);

            assertEquals(MSG_RESET_SUCCESS, result);
            assertEquals("newEncoded$Pass", u.getPassword());
            assertNull(u.getOtp());
            verify(userRepository).save(u);
        }

        @Test
        @DisplayName("Fail - user not found throws RuntimeException")
        void resetPassword_userNotFound() {
            when(userRepository.findByEmail(GHOST_EMAIL)).thenReturn(Optional.empty());

            RuntimeException ex = assertThrows(RuntimeException.class,
                    () -> authService.resetPassword(
                            resetRequest(GHOST_EMAIL, "111111", "NewPass@1")));

            assertEquals(ERR_USER_NOT_FOUND, ex.getMessage());
        }

        @Test
        @DisplayName("Fail - wrong OTP throws RuntimeException")
        void resetPassword_wrongOtp() {
            User u = verifiedUser();
            u.setOtp("555555");
            u.setOtpExpiry(LocalDateTime.now().plusMinutes(5));

            when(userRepository.findByEmail(ANUJ_EMAIL)).thenReturn(Optional.of(u));

            RuntimeException ex = assertThrows(RuntimeException.class,
                    () -> authService.resetPassword(
                            resetRequest(ANUJ_EMAIL, "000000", "NewPass@1")));

            assertEquals(ERR_INVALID_OTP, ex.getMessage());
            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("Fail - expired OTP throws RuntimeException")
        void resetPassword_expiredOtp() {
            User u = verifiedUser();
            u.setOtp("555555");
            u.setOtpExpiry(LocalDateTime.now().minusMinutes(1));

            when(userRepository.findByEmail(ANUJ_EMAIL)).thenReturn(Optional.of(u));

            RuntimeException ex = assertThrows(RuntimeException.class,
                    () -> authService.resetPassword(
                            resetRequest(ANUJ_EMAIL, "555555", "NewPass@1")));

            assertEquals(ERR_INVALID_OTP, ex.getMessage());
            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("Fail - null OTP on user throws RuntimeException")
        void resetPassword_nullOtpOnUser() {
            User u = verifiedUser(); // otp is null by default

            when(userRepository.findByEmail(ANUJ_EMAIL)).thenReturn(Optional.of(u));

            RuntimeException ex = assertThrows(RuntimeException.class,
                    () -> authService.resetPassword(
                            resetRequest(ANUJ_EMAIL, "555555", "NewPass@1")));

            assertEquals(ERR_INVALID_OTP, ex.getMessage());
        }
    }

    // ═════════════════════════════════════════════════════════════════════════
    // 7. LOGOUT
    // ═════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("logout()")
    class LogoutTests {

        @Test
        @DisplayName("Success - token is saved to blacklist")
        void logout_success() {
            String token = "some.jwt.token";

            String result = authService.logout(token);

            assertEquals(MSG_LOGOUT, result);

            ArgumentCaptor<BlacklistedToken> captor =
                    ArgumentCaptor.forClass(BlacklistedToken.class);
            verify(blacklistedTokenRepository).save(captor.capture());
            assertEquals(token, captor.getValue().getToken());
        }

        @Test
        @DisplayName("Success - logout with different token still blacklists it")
        void logout_differentToken() {
            String token = "another.jwt.token.value";

            authService.logout(token);

            ArgumentCaptor<BlacklistedToken> captor =
                    ArgumentCaptor.forClass(BlacklistedToken.class);
            verify(blacklistedTokenRepository).save(captor.capture());
            assertEquals(token, captor.getValue().getToken());
        }
    }
}