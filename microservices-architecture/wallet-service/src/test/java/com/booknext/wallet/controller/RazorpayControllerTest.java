package com.booknext.wallet.controller;

import com.booknext.wallet.dto.WalletDTO;
import com.booknext.wallet.service.RazorpayService;
import com.booknext.wallet.service.WalletService;
import com.booknext.wallet.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RazorpayControllerTest {

    @Mock
    private RazorpayService razorpayService;
    @Mock
    private WalletService walletService;
    @Mock
    private JwtUtil jwtUtil;
    @Mock
    private HttpServletRequest httpRequest;

    @InjectMocks
    private RazorpayController razorpayController;

    @Test
    void createOrder_delegates() {
        when(httpRequest.getHeader("Authorization")).thenReturn("Bearer t");
        when(jwtUtil.extractUserId("t")).thenReturn(7L);
        when(razorpayService.createOrder(100.0, 7L)).thenReturn(Map.of("orderId", "ord_1"));
        WalletDTO.RazorpayOrderRequest req = new WalletDTO.RazorpayOrderRequest(100.0);
        ResponseEntity<Map<String, Object>> res = razorpayController.createOrder(req, httpRequest);
        assertEquals("ord_1", res.getBody().get("orderId"));
    }

    @Test
    void verifyAndCredit_delegates() {
        when(httpRequest.getHeader("Authorization")).thenReturn("Bearer t");
        when(jwtUtil.extractUserId("t")).thenReturn(7L);
        doNothing().when(razorpayService).verifySignature("o", "p", "s");
        WalletDTO.WalletResponse w = WalletDTO.WalletResponse.builder().userId(7L).balance(200.0).build();
        when(walletService.addMoney(eq(7L), any(WalletDTO.AddMoneyRequest.class))).thenReturn(w);
        WalletDTO.RazorpayVerifyRequest req = new WalletDTO.RazorpayVerifyRequest("o", "p", "s", 50.0);
        assertEquals(200.0, razorpayController.verifyAndCredit(req, httpRequest).getBody().getBalance());
        verify(razorpayService).verifySignature("o", "p", "s");
    }

    @Test
    void createOrder_throwsWithoutAuth() {
        when(httpRequest.getHeader("Authorization")).thenReturn(null);
        assertThrows(RuntimeException.class,
                () -> razorpayController.createOrder(new WalletDTO.RazorpayOrderRequest(10.0), httpRequest));
    }
}
