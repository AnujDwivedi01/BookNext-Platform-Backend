package com.booknext.auth.util;

import org.springframework.stereotype.Component;

@Component
public class OtpUtil {

    public String generateOtp() {
        // Generates a 6-digit OTP in range [100000, 999999]
        int otp = (int)(Math.random() * 900000) + 100000;
        return String.valueOf(otp);
    }
}