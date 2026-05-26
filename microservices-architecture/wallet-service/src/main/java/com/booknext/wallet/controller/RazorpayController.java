package com.booknext.wallet.controller;

import com.booknext.wallet.dto.WalletDTO;
import com.booknext.wallet.service.RazorpayService;
import com.booknext.wallet.service.WalletService;
import com.booknext.wallet.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/wallet/razorpay")
@RequiredArgsConstructor
@Slf4j
public class RazorpayController {

    private final RazorpayService razorpayService;
    private final WalletService   walletService;
    private final JwtUtil         jwtUtil;

    // ── POST /wallet/razorpay/create-order ───────────────────────────────────
    // Step 1: Frontend calls this to get a Razorpay order_id before opening popup
    @PostMapping("/create-order")
    public ResponseEntity<Map<String, Object>> createOrder(
            @Valid @RequestBody WalletDTO.RazorpayOrderRequest request,
            HttpServletRequest httpRequest) {

        Long userId = extractUserId(httpRequest);
        Map<String, Object> response = razorpayService.createOrder(request.getAmount(), userId);
        return ResponseEntity.ok(response);
    }

    // ── POST /wallet/razorpay/verify ─────────────────────────────────────────
    // Step 2: After Razorpay popup success, frontend sends payment details here
    // We verify the signature, then credit the wallet
    @PostMapping("/verify")
    public ResponseEntity<WalletDTO.WalletResponse> verifyAndCredit(
            @Valid @RequestBody WalletDTO.RazorpayVerifyRequest request,
            HttpServletRequest httpRequest) {

        Long userId = extractUserId(httpRequest);

        // Verify Razorpay signature — throws exception if invalid
        razorpayService.verifySignature(
                request.getRazorpayOrderId(),
                request.getRazorpayPaymentId(),
                request.getRazorpaySignature()
        );

        // Signature valid → credit wallet
        WalletDTO.AddMoneyRequest addRequest = new WalletDTO.AddMoneyRequest(
                request.getAmount(),
                "Razorpay top-up (Payment ID: " + request.getRazorpayPaymentId() + ")"
        );

        WalletDTO.WalletResponse walletResponse = walletService.addMoney(userId, addRequest);

        log.info("✅ Razorpay payment verified & wallet credited → userId={} amount={}",
                userId, request.getAmount());

        return ResponseEntity.ok(walletResponse);
    }

    // ── Helper ────────────────────────────────────────────────────────────────

    private Long extractUserId(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            throw new RuntimeException("Missing or invalid Authorization header");
        }
        Long userId = jwtUtil.extractUserId(header.substring(7));
        if (userId == null) throw new RuntimeException("userId not found in token");
        return userId;
    }
}