package com.booknext.auth.controller;

import com.booknext.auth.dto.*;
import com.booknext.auth.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    // ================= REGISTER =================
    @PostMapping("/register")
    public String register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    // ================= VERIFY OTP =================
    @PostMapping("/verify")
    public String verify(@RequestParam String email,
            @RequestParam String otp) {
        return authService.verifyOtp(email, otp);
    }

    // ================= RESEND OTP =================
    @PostMapping("/resend")
    public String resend(@RequestParam String email) {
        return authService.resendOtp(email);
    }

    // ================= LOGIN =================
    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    // ================= FORGOT PASSWORD =================
    @PostMapping("/forgot")
    public String forgot(@RequestParam String email) {
        return authService.forgotPassword(email);
    }

    // ================= RESET PASSWORD =================
    @PostMapping("/reset")
    public String reset(@Valid @RequestBody ResetPasswordRequest request) {
        return authService.resetPassword(request);
    }

    // ================= LOGOUT =================
    @PostMapping("/logout")
    public String logout(@RequestHeader("Authorization") String header) {
        return authService.logout(header.substring(7));
    }

    @GetMapping("/users")
    public java.util.List<UserResponse> getAllUsers() {
        return authService.getAllUsers();
    }

    @DeleteMapping("/users/{id}")
    public void deleteUser(@PathVariable Long id) {
        authService.deleteUser(id);
    }
}