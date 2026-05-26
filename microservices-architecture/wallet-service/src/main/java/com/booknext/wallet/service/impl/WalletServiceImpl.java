package com.booknext.wallet.service.impl;

import com.booknext.wallet.dto.WalletDTO;
import com.booknext.wallet.entity.Wallet;
import com.booknext.wallet.entity.WalletTransaction;
import com.booknext.wallet.exception.ResourceNotFoundException;
import com.booknext.wallet.repository.WalletRepository;
import com.booknext.wallet.repository.WalletTransactionRepository;
import com.booknext.wallet.service.WalletService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class WalletServiceImpl implements WalletService {

    private final WalletRepository            walletRepository;
    private final WalletTransactionRepository transactionRepository;
    private final RestTemplate                restTemplate;

    // ✅ Direct port call — same approach as order-service
    private static final String NOTIFICATION_URL =
            "http://localhost:8088/notifications";



    // ─── CREATE WALLET ────────────────────────────────────────────────────────
    @Override
    @Transactional
    public WalletDTO.WalletResponse createWallet(Long userId) {
        if (walletRepository.existsByUserId(userId)) {
            throw new RuntimeException("Wallet already exists for user: " + userId);
        }

        Wallet wallet = Wallet.builder()
                .userId(userId)
                .balance(0.0)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        return mapToWalletResponse(walletRepository.save(wallet));
    }

    // ─── GET WALLET (auto-create if not found) ────────────────────────────────
    @Override
    public WalletDTO.WalletResponse getWallet(Long userId) {
        return mapToWalletResponse(getOrCreateWallet(userId));
    }

    // ─── GET WALLET DETAIL WITH TRANSACTIONS ──────────────────────────────────
    @Override
    public WalletDTO.WalletDetailResponse getWalletDetail(Long userId) {
        Wallet wallet = getOrCreateWallet(userId);

        List<WalletDTO.TransactionResponse> transactions =
                transactionRepository.findByWalletIdOrderByTransactionDateDesc(wallet.getWalletId())
                        .stream()
                        .map(this::mapToTransactionResponse)
                        .collect(Collectors.toList());

        return WalletDTO.WalletDetailResponse.builder()
                .walletId(wallet.getWalletId())
                .userId(wallet.getUserId())
                .balance(wallet.getBalance())
                .createdAt(wallet.getCreatedAt())
                .updatedAt(wallet.getUpdatedAt())
                .transactions(transactions)
                .build();
    }

    // ─── ADD MONEY (CREDIT) ───────────────────────────────────────────────────
    @Override
    @Transactional
    public WalletDTO.WalletResponse addMoney(Long userId, WalletDTO.AddMoneyRequest request) {
        Wallet wallet = getOrCreateWallet(userId);

        wallet.setBalance(wallet.getBalance() + request.getAmount());
        wallet.setUpdatedAt(LocalDateTime.now());
        Wallet saved = walletRepository.save(wallet);

        String desc = (request.getDescription() != null && !request.getDescription().isBlank())
                ? request.getDescription()
                : "Added money to wallet";

        recordTransaction(saved, "CREDIT", request.getAmount(), saved.getBalance(), desc);

        // ✅ Notify: money added to wallet
        sendNotification(
                userId.intValue(),
                "PAYMENT_SUCCESS",
                "💰 ₹" + String.format("%.2f", request.getAmount()) +
                " added to your wallet successfully! " +
                "New balance: ₹" + String.format("%.2f", saved.getBalance()) + "."
        );

        return mapToWalletResponse(saved);
    }

    // ─── DEDUCT MONEY (DEBIT) ─────────────────────────────────────────────────
    @Override
    @Transactional
    public WalletDTO.WalletResponse deductMoney(Long userId, WalletDTO.DeductRequest request) {
        Wallet wallet = getOrCreateWallet(userId);

        if (wallet.getBalance() < request.getAmount()) {
            // ✅ Notify: payment failed — insufficient balance
            sendNotification(
                    userId.intValue(),
                    "PAYMENT_FAILED",
                    "⚠️ Payment of ₹" + String.format("%.2f", request.getAmount()) +
                    " failed. Insufficient wallet balance. " +
                    "Available: ₹" + String.format("%.2f", wallet.getBalance()) + "."
            );
            throw new RuntimeException(
                    "Insufficient wallet balance. Available: ₹" + wallet.getBalance());
        }

        wallet.setBalance(wallet.getBalance() - request.getAmount());
        wallet.setUpdatedAt(LocalDateTime.now());
        Wallet saved = walletRepository.save(wallet);

        recordTransaction(saved, "DEBIT", request.getAmount(), saved.getBalance(),
                request.getDescription());

        // ✅ Notify: payment deducted successfully
        sendNotification(
                userId.intValue(),
                "PAYMENT_SUCCESS",
                "💳 ₹" + String.format("%.2f", request.getAmount()) +
                " debited from your wallet. " +
                "Remaining balance: ₹" + String.format("%.2f", saved.getBalance()) + ". " +
                (request.getDescription() != null ? request.getDescription() : "")
        );

        return mapToWalletResponse(saved);
    }

    // ─── TRANSFER MONEY ───────────────────────────────────────────────────────
    @Override
    @Transactional
    public void transferMoney(Long fromUserId, WalletDTO.TransferRequest request) {
        if (fromUserId.equals(request.getToUserId())) {
            throw new RuntimeException(
                    "Cannot transfer money to yourself");
        }

        // Deduct from sender
        Wallet sender = getOrCreateWallet(fromUserId);
        if (sender.getBalance() < request.getAmount()) {
            sendNotification(
                    fromUserId.intValue(),
                    "PAYMENT_FAILED",
                    "⚠️ Transfer of ₹" + String.format("%.2f", request.getAmount()) +
                    " failed. Insufficient balance. " +
                    "Available: ₹" + String.format("%.2f", sender.getBalance()) + "."
            );
            throw new RuntimeException(
                    "Insufficient wallet balance. Available: ₹" + sender.getBalance());
        }

        sender.setBalance(sender.getBalance() - request.getAmount());
        sender.setUpdatedAt(LocalDateTime.now());
        Wallet savedSender = walletRepository.save(sender);

        String note = (request.getDescription() != null && !request.getDescription().isBlank())
                ? request.getDescription()
                : "Transfer to user #" + request.getToUserId();

        recordTransaction(savedSender, "DEBIT", request.getAmount(),
                savedSender.getBalance(), "Sent: " + note);

        // Credit to receiver
        Wallet receiver = getOrCreateWallet(request.getToUserId());
        receiver.setBalance(receiver.getBalance() + request.getAmount());
        receiver.setUpdatedAt(LocalDateTime.now());
        Wallet savedReceiver = walletRepository.save(receiver);

        recordTransaction(savedReceiver, "CREDIT", request.getAmount(),
                savedReceiver.getBalance(),
                "Received from user #" + fromUserId +
                (note.startsWith("Transfer") ? "" : ": " + note));

        // ✅ Notify sender
        sendNotification(
                fromUserId.intValue(),
                "PAYMENT_SUCCESS",
                "💸 ₹" + String.format("%.2f", request.getAmount()) +
                " transferred successfully. " +
                "Remaining balance: ₹" + String.format("%.2f", savedSender.getBalance()) + "."
        );

        // ✅ Notify receiver
        sendNotification(
                request.getToUserId().intValue(),
                "PAYMENT_SUCCESS",
                "💰 ₹" + String.format("%.2f", request.getAmount()) +
                " received in your wallet from user #" + fromUserId + ". " +
                "New balance: ₹" + String.format("%.2f", savedReceiver.getBalance()) + "."
        );
    }

    // ─── GET TRANSACTIONS ─────────────────────────────────────────────────────
    @Override
    public List<WalletDTO.TransactionResponse> getTransactions(Long userId) {
        Wallet wallet = getOrCreateWallet(userId);
        return transactionRepository
                .findByWalletIdOrderByTransactionDateDesc(wallet.getWalletId())
                .stream()
                .map(this::mapToTransactionResponse)
                .collect(Collectors.toList());
    }

    // ─── GET ALL WALLETS (Admin) ──────────────────────────────────────────────
    @Override
    public List<WalletDTO.WalletResponse> getAllWallets() {
        return walletRepository.findAll()
                .stream()
                .map(this::mapToWalletResponse)
                .collect(Collectors.toList());
    }

    // ─── NOTIFICATION HELPER ──────────────────────────────────────────────────

    private void sendNotification(int userId, String type, String message) {
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("userId",  userId);
            payload.put("type",    type);
            payload.put("message", message);
            restTemplate.postForEntity(NOTIFICATION_URL, payload, Map.class);
            log.info("✅ Notification sent → userId={} type={}", userId, type);
        } catch (Exception e) {
            log.warn("⚠️ Notification failed (non-blocking) userId={} type={}: {}",
                    userId, type, e.getMessage());
        }
    }

    // ─── PRIVATE HELPERS ──────────────────────────────────────────────────────

    private Wallet getOrCreateWallet(Long userId) {
        return walletRepository.findByUserId(userId).orElseGet(() -> {
            Wallet wallet = Wallet.builder()
                    .userId(userId)
                    .balance(0.0)
                    .createdAt(LocalDateTime.now())
                    .updatedAt(LocalDateTime.now())
                    .build();
            return walletRepository.save(wallet);
        });
    }

    private void recordTransaction(Wallet wallet, String type, Double amount,
                                   Double balanceAfter, String description) {
        WalletTransaction tx = WalletTransaction.builder()
                .walletId(wallet.getWalletId())
                .userId(wallet.getUserId())
                .type(type)
                .amount(amount)
                .balanceAfter(balanceAfter)
                .description(description)
                .transactionDate(LocalDateTime.now())
                .build();
        transactionRepository.save(tx);
    }

    private WalletDTO.WalletResponse mapToWalletResponse(Wallet wallet) {
        return WalletDTO.WalletResponse.builder()
                .walletId(wallet.getWalletId())
                .userId(wallet.getUserId())
                .balance(wallet.getBalance())
                .createdAt(wallet.getCreatedAt())
                .updatedAt(wallet.getUpdatedAt())
                .build();
    }

    private WalletDTO.TransactionResponse mapToTransactionResponse(WalletTransaction tx) {
        return WalletDTO.TransactionResponse.builder()
                .transactionId(tx.getTransactionId())
                .walletId(tx.getWalletId())
                .userId(tx.getUserId())
                .type(tx.getType())
                .amount(tx.getAmount())
                .balanceAfter(tx.getBalanceAfter())
                .description(tx.getDescription())
                .transactionDate(tx.getTransactionDate())
                .build();
    }
}