package com.booknext.wallet.service;

import com.booknext.wallet.dto.WalletDTO;

import java.util.List;

public interface WalletService {

    // Create wallet for a user (called on first access or during registration)
    WalletDTO.WalletResponse createWallet(Long userId);

    // Get wallet by userId (auto-creates if doesn't exist)
    WalletDTO.WalletResponse getWallet(Long userId);

    // Get wallet with full transaction history
    WalletDTO.WalletDetailResponse getWalletDetail(Long userId);

    // Add money (credit) to wallet
    WalletDTO.WalletResponse addMoney(Long userId, WalletDTO.AddMoneyRequest request);

    // Deduct money (debit) from wallet — used for WALLET order payments
    WalletDTO.WalletResponse deductMoney(Long userId, WalletDTO.DeductRequest request);

    // Transfer money from one user wallet to another
    void transferMoney(Long fromUserId, WalletDTO.TransferRequest request);

    // Get transaction history for a user
    List<WalletDTO.TransactionResponse> getTransactions(Long userId);

    // Get all wallets (Admin only)
    List<WalletDTO.WalletResponse> getAllWallets();
}