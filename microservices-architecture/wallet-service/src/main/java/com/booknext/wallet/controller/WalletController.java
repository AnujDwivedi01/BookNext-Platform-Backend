package com.booknext.wallet.controller;

import com.booknext.wallet.dto.WalletDTO;
import com.booknext.wallet.service.WalletService;
import com.booknext.wallet.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/wallet")
@RequiredArgsConstructor
@Slf4j
public class WalletController {

    private final WalletService walletService;
    private final JwtUtil jwtUtil;

    // ── Helper: extract userId from JWT ──────────────────────────────────────
    private Long extractUserId(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            throw new RuntimeException("Missing or invalid Authorization header");
        }
        String token = header.substring(7);
        Long userId = jwtUtil.extractUserId(token);
        if (userId == null) {
            throw new RuntimeException("userId not found in token");
        }
        return userId;
    }

    // ── GET /wallet/my — Get my wallet with balance ───────────────────────────
    @GetMapping("/my")
    public ResponseEntity<WalletDTO.WalletResponse> getMyWallet(HttpServletRequest request) {
        Long userId = extractUserId(request);
        return ResponseEntity.ok(walletService.getWallet(userId));
    }

    // ── GET /wallet/my/detail — Get my wallet with full transaction history ───
    @GetMapping("/my/detail")
    public ResponseEntity<WalletDTO.WalletDetailResponse> getMyWalletDetail(HttpServletRequest request) {
        Long userId = extractUserId(request);
        return ResponseEntity.ok(walletService.getWalletDetail(userId));
    }

    // ── GET /wallet/my/transactions — Get my transaction history ─────────────
    @GetMapping("/my/transactions")
    public ResponseEntity<List<WalletDTO.TransactionResponse>> getMyTransactions(HttpServletRequest request) {
        Long userId = extractUserId(request);
        return ResponseEntity.ok(walletService.getTransactions(userId));
    }

    // ── POST /wallet/add — Add money to my wallet ─────────────────────────────
    @PostMapping("/add")
    public ResponseEntity<WalletDTO.WalletResponse> addMoney(
            @Valid @RequestBody WalletDTO.AddMoneyRequest addRequest,
            HttpServletRequest request) {

        Long userId = extractUserId(request);
        return ResponseEntity.ok(walletService.addMoney(userId, addRequest));
    }

    // ── POST /wallet/deduct — Deduct money from my wallet ────────────────────
    // Used when placing an order with WALLET payment method
    @PostMapping("/deduct")
    public ResponseEntity<WalletDTO.WalletResponse> deductMoney(
            @Valid @RequestBody WalletDTO.DeductRequest deductRequest,
            HttpServletRequest request) {

        Long userId = extractUserId(request);
        return ResponseEntity.ok(walletService.deductMoney(userId, deductRequest));
    }

    // ── POST /wallet/transfer — Transfer money to another user ───────────────
    @PostMapping("/transfer")
    public ResponseEntity<String> transferMoney(
            @Valid @RequestBody WalletDTO.TransferRequest transferRequest,
            HttpServletRequest request) {

        Long userId = extractUserId(request);
        walletService.transferMoney(userId, transferRequest);
        return ResponseEntity.ok("Transfer successful");
    }

    // ── POST /wallet/internal/refund — Internal refund from order-service ─────
    // This endpoint is permit-all (no JWT needed) — only called server-to-server
    // from order-service when a wallet-paid order is cancelled.
    // The security config must allow: .requestMatchers("/wallet/internal/**").permitAll()
    @PostMapping("/internal/refund")
    public ResponseEntity<WalletDTO.WalletResponse> internalRefund(
            @RequestBody Map<String, Object> payload) {

        Long   userId      = Long.valueOf(payload.get("userId").toString());
        Double amount      = Double.valueOf(payload.get("amount").toString());
        String description = payload.getOrDefault("description", "Order refund").toString();

        log.info("💰 Internal refund request → userId={} amount={}", userId, amount);

        WalletDTO.AddMoneyRequest addRequest = new WalletDTO.AddMoneyRequest(amount, description);
        WalletDTO.WalletResponse result = walletService.addMoney(userId, addRequest);

        log.info("✅ Internal refund completed → userId={} newBalance={}", userId, result.getBalance());
        return ResponseEntity.ok(result);
    }

    // ── GET /wallet/all — Get all wallets (ADMIN only) ────────────────────────
    @GetMapping("/all")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<WalletDTO.WalletResponse>> getAllWallets() {
        return ResponseEntity.ok(walletService.getAllWallets());
    }

    // ── GET /wallet/user/{userId} — Get wallet of any user (ADMIN only) ───────
    @GetMapping("/user/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<WalletDTO.WalletDetailResponse> getUserWallet(@PathVariable Long userId) {
        return ResponseEntity.ok(walletService.getWalletDetail(userId));
    }
}