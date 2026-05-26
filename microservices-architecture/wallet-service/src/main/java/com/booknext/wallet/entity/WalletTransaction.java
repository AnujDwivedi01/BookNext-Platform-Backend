package com.booknext.wallet.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "wallet_transactions")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WalletTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long transactionId;

    @Column(nullable = false)
    private Long walletId;

    @Column(nullable = false)
    private Long userId;

    // CREDIT or DEBIT
    @Column(nullable = false)
    private String type;

    @Column(nullable = false)
    private Double amount;

    // Balance after this transaction
    @Column(nullable = false)
    private Double balanceAfter;

    // e.g. "Added money", "Order payment for #12", "Refund for order #10"
    @Column(nullable = false)
    private String description;

    @Column(nullable = false)
    private LocalDateTime transactionDate;
}