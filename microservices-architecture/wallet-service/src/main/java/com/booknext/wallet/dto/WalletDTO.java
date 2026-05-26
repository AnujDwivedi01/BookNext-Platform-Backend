package com.booknext.wallet.dto;

import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

public class WalletDTO {

    // ─── Request: Add Money ───────────────────────────────────────────────────
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AddMoneyRequest {

        @NotNull(message = "Amount is required")
        @Min(value = 1, message = "Minimum top-up amount is ₹1")
        @Max(value = 100000, message = "Maximum top-up amount is ₹1,00,000")
        private Double amount;

        private String description; // optional
    }

    // ─── Request: Deduct Money ────────────────────────────────────────────────
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DeductRequest {

        @NotNull(message = "Amount is required")
        @Min(value = 1, message = "Amount must be at least ₹1")
        private Double amount;

        @NotBlank(message = "Description is required")
        private String description;
    }

    // ─── Request: Transfer Money ──────────────────────────────────────────────
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TransferRequest {

        @NotNull(message = "Recipient user ID is required")
        private Long toUserId;

        @NotNull(message = "Amount is required")
        @Min(value = 1, message = "Minimum transfer amount is ₹1")
        private Double amount;

        private String description;
    }

    // ─── Request: Create Razorpay Order ──────────────────────────────────────
    // Step 1 — frontend sends amount, backend creates Razorpay order
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RazorpayOrderRequest {

        @NotNull(message = "Amount is required")
        @Min(value = 1, message = "Minimum amount is ₹1")
        @Max(value = 100000, message = "Maximum amount is ₹1,00,000")
        private Double amount;
    }

    // ─── Request: Verify Razorpay Payment ────────────────────────────────────
    // Step 2 — frontend sends these 3 fields after Razorpay popup succeeds
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RazorpayVerifyRequest {

        @NotBlank(message = "razorpayOrderId is required")
        private String razorpayOrderId;   // from Razorpay response

        @NotBlank(message = "razorpayPaymentId is required")
        private String razorpayPaymentId; // from Razorpay response

        @NotBlank(message = "razorpaySignature is required")
        private String razorpaySignature; // from Razorpay response

        @NotNull(message = "Amount is required")
        @Min(value = 1, message = "Amount must be at least ₹1")
        private Double amount;            // original amount in rupees
    }

    // ─── Response: Wallet ─────────────────────────────────────────────────────
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class WalletResponse {
        private Long          walletId;
        private Long          userId;
        private Double        balance;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }

    // ─── Response: Transaction ────────────────────────────────────────────────
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TransactionResponse {
        private Long          transactionId;
        private Long          walletId;
        private Long          userId;
        private String        type;           // CREDIT / DEBIT
        private Double        amount;
        private Double        balanceAfter;
        private String        description;
        private LocalDateTime transactionDate;
    }

    // ─── Response: Wallet with Transactions ───────────────────────────────────
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class WalletDetailResponse {
        private Long                     walletId;
        private Long                     userId;
        private Double                   balance;
        private LocalDateTime            createdAt;
        private LocalDateTime            updatedAt;
        private List<TransactionResponse> transactions;
    }
}