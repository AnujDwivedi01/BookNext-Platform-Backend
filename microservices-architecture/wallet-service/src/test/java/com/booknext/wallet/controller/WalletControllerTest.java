package com.booknext.wallet.controller;

import com.booknext.wallet.dto.WalletDTO;
import com.booknext.wallet.service.WalletService;
import com.booknext.wallet.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WalletControllerTest {

    @Mock
    private WalletService walletService;
    @Mock
    private JwtUtil jwtUtil;
    @Mock
    private HttpServletRequest request;

    @InjectMocks
    private WalletController walletController;

    @Test
    void getMyWalletDelegatesUsingTokenUserId() {
        when(request.getHeader("Authorization")).thenReturn("Bearer token");
        when(jwtUtil.extractUserId("token")).thenReturn(5L);
        WalletDTO.WalletResponse wallet = WalletDTO.WalletResponse.builder().userId(5L).balance(100.0).build();
        when(walletService.getWallet(5L)).thenReturn(wallet);

        ResponseEntity<WalletDTO.WalletResponse> response = walletController.getMyWallet(request);

        assertEquals(200, response.getStatusCode().value());
        assertEquals(5L, response.getBody().getUserId());
    }

    @Test
    void addMoneyDelegatesToService() {
        when(request.getHeader("Authorization")).thenReturn("Bearer token");
        when(jwtUtil.extractUserId("token")).thenReturn(5L);
        WalletDTO.AddMoneyRequest addReq = new WalletDTO.AddMoneyRequest(50.0, "topup");
        WalletDTO.WalletResponse wallet = WalletDTO.WalletResponse.builder().userId(5L).balance(150.0).build();
        when(walletService.addMoney(5L, addReq)).thenReturn(wallet);

        ResponseEntity<WalletDTO.WalletResponse> response = walletController.addMoney(addReq, request);

        assertEquals(150.0, response.getBody().getBalance());
    }

    @Test
    void transferMoneyReturnsSuccessMessage() {
        when(request.getHeader("Authorization")).thenReturn("Bearer token");
        when(jwtUtil.extractUserId("token")).thenReturn(5L);
        WalletDTO.TransferRequest transfer = new WalletDTO.TransferRequest(6L, 20.0, "split");

        ResponseEntity<String> response = walletController.transferMoney(transfer, request);

        assertEquals("Transfer successful", response.getBody());
        verify(walletService).transferMoney(5L, transfer);
    }

    @Test
    void internalRefundBuildsAddRequestAndCallsService() {
        WalletDTO.WalletResponse wallet = WalletDTO.WalletResponse.builder().userId(5L).balance(120.0).build();
        when(walletService.addMoney(5L, new WalletDTO.AddMoneyRequest(20.0, "refund")))
                .thenReturn(wallet);

        ResponseEntity<WalletDTO.WalletResponse> response = walletController.internalRefund(
                Map.of("userId", 5, "amount", 20.0, "description", "refund"));

        assertEquals(120.0, response.getBody().getBalance());
    }

    @Test
    void getAllWalletsDelegates() {
        when(walletService.getAllWallets()).thenReturn(List.of(WalletDTO.WalletResponse.builder().userId(1L).build()));

        ResponseEntity<List<WalletDTO.WalletResponse>> response = walletController.getAllWallets();

        assertEquals(1, response.getBody().size());
    }

    @Test
    void throwsOnMissingAuthorizationHeader() {
        when(request.getHeader("Authorization")).thenReturn(null);

        assertThrows(RuntimeException.class, () -> walletController.getMyWallet(request));
    }

    @Test
    void getMyWalletDetail_delegates() {
        when(request.getHeader("Authorization")).thenReturn("Bearer token");
        when(jwtUtil.extractUserId("token")).thenReturn(5L);
        WalletDTO.WalletDetailResponse detail = WalletDTO.WalletDetailResponse.builder()
                .userId(5L).balance(10.0).build();
        when(walletService.getWalletDetail(5L)).thenReturn(detail);
        assertEquals(detail, walletController.getMyWalletDetail(request).getBody());
    }

    @Test
    void getMyTransactions_delegates() {
        when(request.getHeader("Authorization")).thenReturn("Bearer token");
        when(jwtUtil.extractUserId("token")).thenReturn(5L);
        when(walletService.getTransactions(5L)).thenReturn(List.of());
        assertEquals(0, walletController.getMyTransactions(request).getBody().size());
    }

    @Test
    void deductMoney_delegates() {
        when(request.getHeader("Authorization")).thenReturn("Bearer token");
        when(jwtUtil.extractUserId("token")).thenReturn(5L);
        WalletDTO.DeductRequest dr = new WalletDTO.DeductRequest(10.0, "order");
        WalletDTO.WalletResponse w = WalletDTO.WalletResponse.builder().balance(90.0).build();
        when(walletService.deductMoney(5L, dr)).thenReturn(w);
        assertEquals(90.0, walletController.deductMoney(dr, request).getBody().getBalance());
    }

    @Test
    void getUserWallet_admin() {
        WalletDTO.WalletDetailResponse d = WalletDTO.WalletDetailResponse.builder().userId(8L).build();
        when(walletService.getWalletDetail(8L)).thenReturn(d);
        assertEquals(8L, walletController.getUserWallet(8L).getBody().getUserId());
    }
}
