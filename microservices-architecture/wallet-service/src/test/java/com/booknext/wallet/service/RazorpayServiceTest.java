package com.booknext.wallet.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RazorpayServiceTest {

    private final RazorpayService razorpayService = new RazorpayService();

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(razorpayService, "keyId", "rzp_test_dummy");
        ReflectionTestUtils.setField(razorpayService, "keySecret", "dummy_secret_value_32_chars_long_!!");
    }

    @Test
    void verifySignature_rejectsInvalidSignature() {
        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> razorpayService.verifySignature("order_1", "pay_1", "not-a-real-signature"));
        assertTrue(ex.getMessage().toLowerCase().contains("verification")
                || ex.getMessage().toLowerCase().contains("payment")
                || ex.getMessage().toLowerCase().contains("signature"));
    }
}
