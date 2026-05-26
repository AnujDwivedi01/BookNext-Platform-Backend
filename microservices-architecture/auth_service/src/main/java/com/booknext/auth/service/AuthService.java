package com.booknext.auth.service;

import com.booknext.auth.dto.LoginRequest;
import com.booknext.auth.dto.LoginResponse;
import com.booknext.auth.dto.RegisterRequest;
import com.booknext.auth.dto.ResetPasswordRequest;

public interface AuthService {
    String register(RegisterRequest request);

    String verifyOtp(String email, String otp);

    String resendOtp(String email);

    //  Return type changed from String LoginResponse
    LoginResponse login(LoginRequest request);

    String forgotPassword(String email);

    String resetPassword(ResetPasswordRequest request);

    String logout(String token);
    java.util.List<com.booknext.auth.dto.UserResponse> getAllUsers();
    void deleteUser(Long userId);
}