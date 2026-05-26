package com.booknext.auth.util;

import org.junit.jupiter.api.RepeatedTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OtpUtilTest {

    private final OtpUtil otpUtil = new OtpUtil();

    @RepeatedTest(5)
    void generateOtpReturnsSixDigitNumericCode() {
        String otp = otpUtil.generateOtp();

        assertEquals(6, otp.length());
        assertTrue(otp.matches("\\d{6}"));
        assertTrue(Integer.parseInt(otp) >= 100000);
        assertTrue(Integer.parseInt(otp) <= 999999);
    }
}
