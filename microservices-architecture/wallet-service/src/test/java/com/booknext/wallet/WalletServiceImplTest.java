package com.booknext.wallet;

import com.booknext.wallet.dto.WalletDTO;
import com.booknext.wallet.entity.Wallet;
import com.booknext.wallet.entity.WalletTransaction;
import com.booknext.wallet.repository.WalletRepository;
import com.booknext.wallet.repository.WalletTransactionRepository;
import com.booknext.wallet.service.impl.WalletServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WalletServiceImplTest {

    @Mock
    private WalletRepository walletRepository;
    @Mock
    private WalletTransactionRepository transactionRepository;
    @Mock
    private RestTemplate restTemplate;

    @InjectMocks
    private WalletServiceImpl walletService;

    @Test
    void createWalletThrowsWhenAlreadyExists() {
        when(walletRepository.existsByUserId(11L)).thenReturn(true);

        RuntimeException ex = assertThrows(RuntimeException.class, () -> walletService.createWallet(11L));
        assertTrue(ex.getMessage().contains("Wallet already exists"));
    }

    @Test
    void createWalletCreatesForNewUser() {
        when(walletRepository.existsByUserId(11L)).thenReturn(false);
        when(walletRepository.save(any(Wallet.class))).thenAnswer(inv -> {
            Wallet w = inv.getArgument(0);
            w.setWalletId(100L);
            return w;
        });

        WalletDTO.WalletResponse response = walletService.createWallet(11L);

        assertEquals(11L, response.getUserId());
        assertEquals(0.0, response.getBalance());
    }

    @Test
    void addMoneyUpdatesBalanceAndRecordsTransaction() {
        Wallet wallet = wallet(100L, 11L, 100.0);
        when(walletRepository.findByUserId(11L)).thenReturn(Optional.of(wallet));
        when(walletRepository.save(any(Wallet.class))).thenAnswer(inv -> inv.getArgument(0));

        WalletDTO.AddMoneyRequest request = new WalletDTO.AddMoneyRequest(50.0, "");
        WalletDTO.WalletResponse response = walletService.addMoney(11L, request);

        assertEquals(150.0, response.getBalance());
        verify(transactionRepository).save(any(WalletTransaction.class));
        verify(restTemplate).postForEntity(eq("http://localhost:8088/notifications"), any(Map.class), eq(Map.class));
    }

    @Test
    void deductMoneyThrowsOnInsufficientBalance() {
        Wallet wallet = wallet(100L, 11L, 20.0);
        when(walletRepository.findByUserId(11L)).thenReturn(Optional.of(wallet));

        WalletDTO.DeductRequest request = new WalletDTO.DeductRequest(100.0, "order #1");
        RuntimeException ex = assertThrows(RuntimeException.class, () -> walletService.deductMoney(11L, request));

        assertTrue(ex.getMessage().contains("Insufficient wallet balance"));
        verify(transactionRepository, never()).save(any(WalletTransaction.class));
    }

    @Test
    void deductMoneyDebitsWhenBalanceAvailable() {
        Wallet wallet = wallet(100L, 11L, 200.0);
        when(walletRepository.findByUserId(11L)).thenReturn(Optional.of(wallet));
        when(walletRepository.save(any(Wallet.class))).thenAnswer(inv -> inv.getArgument(0));

        WalletDTO.DeductRequest request = new WalletDTO.DeductRequest(50.0, "order #1");
        WalletDTO.WalletResponse response = walletService.deductMoney(11L, request);

        assertEquals(150.0, response.getBalance());
        verify(transactionRepository).save(any(WalletTransaction.class));
        verify(restTemplate, atLeastOnce())
                .postForEntity(eq("http://localhost:8088/notifications"), any(Map.class), eq(Map.class));
    }

    @Test
    void transferMoneyMovesFundsBetweenWallets() {
        Wallet sender = wallet(100L, 11L, 300.0);
        Wallet receiver = wallet(101L, 22L, 50.0);

        when(walletRepository.findByUserId(11L)).thenReturn(Optional.of(sender));
        when(walletRepository.findByUserId(22L)).thenReturn(Optional.of(receiver));
        when(walletRepository.save(any(Wallet.class))).thenAnswer(inv -> inv.getArgument(0));

        WalletDTO.TransferRequest request = new WalletDTO.TransferRequest(22L, 100.0, "rent split");
        walletService.transferMoney(11L, request);

        assertEquals(200.0, sender.getBalance());
        assertEquals(150.0, receiver.getBalance());
        verify(transactionRepository, atLeastOnce()).save(any(WalletTransaction.class));
    }

    @Test
    void transferMoneyThrowsForSelfTransfer() {
        WalletDTO.TransferRequest request = new WalletDTO.TransferRequest(11L, 100.0, "oops");
        RuntimeException ex = assertThrows(RuntimeException.class, () -> walletService.transferMoney(11L, request));

        assertEquals("Cannot transfer money to yourself", ex.getMessage());
    }

    @Test
    void getWalletDetailIncludesTransactions() {
        Wallet wallet = wallet(100L, 11L, 300.0);
        WalletTransaction tx = WalletTransaction.builder()
                .transactionId(1L)
                .walletId(100L)
                .userId(11L)
                .type("CREDIT")
                .amount(300.0)
                .balanceAfter(300.0)
                .description("seed")
                .transactionDate(LocalDateTime.now())
                .build();
        when(walletRepository.findByUserId(11L)).thenReturn(Optional.of(wallet));
        when(transactionRepository.findByWalletIdOrderByTransactionDateDesc(100L)).thenReturn(List.of(tx));

        WalletDTO.WalletDetailResponse response = walletService.getWalletDetail(11L);

        assertEquals(1, response.getTransactions().size());
        assertEquals("CREDIT", response.getTransactions().get(0).getType());
    }

    @Test
    void getTransactionsAutoCreatesWalletWhenMissing() {
        when(walletRepository.findByUserId(11L)).thenReturn(Optional.empty());
        when(walletRepository.save(any(Wallet.class))).thenAnswer(inv -> {
            Wallet w = inv.getArgument(0);
            w.setWalletId(120L);
            return w;
        });
        when(transactionRepository.findByWalletIdOrderByTransactionDateDesc(120L)).thenReturn(List.of());

        List<WalletDTO.TransactionResponse> responses = walletService.getTransactions(11L);

        assertTrue(responses.isEmpty());
        ArgumentCaptor<Wallet> captor = ArgumentCaptor.forClass(Wallet.class);
        verify(walletRepository).save(captor.capture());
        assertEquals(11L, captor.getValue().getUserId());
    }

    private Wallet wallet(Long walletId, Long userId, Double balance) {
        return Wallet.builder()
                .walletId(walletId)
                .userId(userId)
                .balance(balance)
                .createdAt(LocalDateTime.now().minusDays(1))
                .updatedAt(LocalDateTime.now())
                .build();
    }
}
