package com.booknext.auth.service.impl;

import com.booknext.auth.dto.*;
import com.booknext.auth.entity.*;
import com.booknext.auth.repository.*;
import com.booknext.auth.util.JwtUtil;
import com.booknext.auth.service.AuthService;
import com.booknext.auth.service.EmailService;
import com.booknext.auth.util.OtpUtil;

import lombok.RequiredArgsConstructor;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {



    private final UserRepository userRepository;
    private final OtpUtil otpUtil;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final BlacklistedTokenRepository blacklistedTokenRepository;

    // ================= REGISTER =================
    @Override
    public String register(RegisterRequest request) {

        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new RuntimeException("User already exists");
        }

        String otp = otpUtil.generateOtp();

        Role role = Role.USER;

        User user = User.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(role)
                .verified(false)
                .otp(otp)
                .otpExpiry(LocalDateTime.now().plusMinutes(5))
                .build();

        userRepository.save(user);
        emailService.sendOtpEmail(user.getEmail(), otp);

        return "OTP sent to email";
    }

    // ================= VERIFY OTP =================
    @Override
    public String verifyOtp(String email, String otp) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (user.getOtp() == null ||
                !user.getOtp().equals(otp) ||
                user.getOtpExpiry().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("Invalid or expired OTP");
        }

        user.setVerified(true);
        user.setOtp(null);

        userRepository.save(user);

        return "Account verified successfully";
    }

    // ================= RESEND OTP =================
    @Override
    public String resendOtp(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        String otp = otpUtil.generateOtp();

        user.setOtp(otp);
        user.setOtpExpiry(LocalDateTime.now().plusMinutes(5));

        userRepository.save(user);
        emailService.sendOtpEmail(email, otp);

        return "OTP resent successfully";
    }

    // ================= LOGIN =================
    
    @Override
    public LoginResponse login(LoginRequest request) {

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (!user.isVerified()) {
            throw new RuntimeException("Please verify your account first");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new RuntimeException("Invalid password");
        }

        //  Pass userId so it gets embedded in the JWT claims
        String token = jwtUtil.generateToken(user.getEmail(), user.getRole().name(), user.getUserId());

        return LoginResponse.builder()
                .token(token)
                .userId(user.getUserId())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .role(user.getRole().name())
                .build();
    }

    // ================= FORGOT PASSWORD =================
    @Override
    public String forgotPassword(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        String otp = otpUtil.generateOtp();

        user.setOtp(otp);
        user.setOtpExpiry(LocalDateTime.now().plusMinutes(5));

        userRepository.save(user);
        emailService.sendOtpEmail(email, otp);

        return "OTP sent for password reset";
    }

    // ================= RESET PASSWORD =================
    @Override
    public String resetPassword(ResetPasswordRequest request) {

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (user.getOtp() == null ||
                !user.getOtp().equals(request.getOtp()) ||
                user.getOtpExpiry().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("Invalid or expired OTP");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setOtp(null);
        user.setOtpExpiry(null);   // invalidate used OTP — cannot be replayed

        userRepository.save(user);

        return "Password reset successful";
    }

    // ================= LOGOUT =================
    @Override
    public String logout(String token) {

        blacklistedTokenRepository.save(
                BlacklistedToken.builder().token(token).build());

        return "Logged out successfully";
    }

    @Override
    public java.util.List<UserResponse> getAllUsers() {
        return userRepository.findAll().stream()
                .map(user -> UserResponse.builder()
                        .userId(user.getUserId())
                        .fullName(user.getFullName())
                        .email(user.getEmail())
                        .role(user.getRole().name())
                        .verified(user.isVerified())
                        .build())
                .collect(java.util.stream.Collectors.toList());
    }

    @Override
    public void deleteUser(Long userId) {
        User target = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Protect admin accounts — cannot be deleted
        if (target.getRole() == Role.ADMIN) {
            throw new RuntimeException("Administrator accounts cannot be deleted");
        }

        userRepository.deleteById(userId);
    }
}