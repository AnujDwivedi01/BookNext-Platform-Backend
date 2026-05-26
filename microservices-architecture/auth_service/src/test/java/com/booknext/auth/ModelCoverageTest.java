package com.booknext.auth;

import com.booknext.auth.dto.LoginRequest;
import com.booknext.auth.dto.LoginResponse;
import com.booknext.auth.dto.OrderEmailRequest;
import com.booknext.auth.dto.RegisterRequest;
import com.booknext.auth.dto.ResetPasswordRequest;
import com.booknext.auth.entity.BlacklistedToken;
import com.booknext.auth.entity.Role;
import com.booknext.auth.entity.User;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModelCoverageTest {

    @Test
    void loginRequestSupportsDataMethods() {
        LoginRequest first = new LoginRequest();
        first.setEmail("a@example.com");
        first.setPassword("Strong@Pass1");

        LoginRequest second = new LoginRequest();
        second.setEmail("a@example.com");
        second.setPassword("Strong@Pass1");

        assertEquals("a@example.com", first.getEmail());
        assertEquals("Strong@Pass1", first.getPassword());
        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
        assertTrue(first.toString().contains("a@example.com"));
    }

    @Test
    void registerRequestSupportsDataMethods() {
        RegisterRequest first = new RegisterRequest();
        first.setFullName("Reader");
        first.setEmail("reader@example.com");
        first.setPassword("Strong@Pass1");

        RegisterRequest second = new RegisterRequest();
        second.setFullName("Reader");
        second.setEmail("reader@example.com");
        second.setPassword("Strong@Pass1");

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
        assertTrue(first.toString().contains("Reader"));
    }

    @Test
    void resetPasswordRequestSupportsDataMethods() {
        ResetPasswordRequest first = new ResetPasswordRequest();
        first.setEmail("reader@example.com");
        first.setOtp("123456");
        first.setNewPassword("Strong@Pass1");

        ResetPasswordRequest second = new ResetPasswordRequest();
        second.setEmail("reader@example.com");
        second.setOtp("123456");
        second.setNewPassword("Strong@Pass1");

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
        assertTrue(first.toString().contains("123456"));
    }

    @Test
    void loginResponseSupportsBuilderAndAllArgsConstructor() {
        LoginResponse response = LoginResponse.builder()
                .token("token")
                .userId(1L)
                .email("reader@example.com")
                .fullName("Reader")
                .role("USER")
                .build();
        LoginResponse sameResponse = new LoginResponse("token", 1L, "reader@example.com", "Reader", "USER");

        assertEquals(response, sameResponse);
        assertEquals(response.hashCode(), sameResponse.hashCode());
        assertTrue(response.toString().contains("token"));
    }

    @Test
    void orderEmailRequestAndNestedItemSupportGeneratedMethods() {
        LocalDateTime orderDate = LocalDateTime.of(2026, 5, 7, 12, 0);
        OrderEmailRequest.OrderItemInfo item = OrderEmailRequest.OrderItemInfo.builder()
                .bookId(5L)
                .bookTitle("Gamma Book")
                .bookAuthor("Author G")
                .price(199.0)
                .quantity(2)
                .subtotal(398.0)
                .build();
        OrderEmailRequest request = OrderEmailRequest.builder()
                .orderId(200L)
                .fullName("Reader")
                .mobileNumber("9999999999")
                .flatNumber("Flat 12")
                .city("Delhi")
                .pincode("110001")
                .state("Delhi")
                .modeOfPayment("UPI")
                .totalAmount(398.0)
                .orderDate(orderDate)
                .userEmail("reader@example.com")
                .items(List.of(item))
                .build();
        OrderEmailRequest sameRequest = new OrderEmailRequest(200L, "Reader", "9999999999",
                "Flat 12", "Delhi", "110001", "Delhi", "UPI", 398.0, orderDate,
                "reader@example.com", List.of(item));

        assertEquals(request, sameRequest);
        assertEquals(request.hashCode(), sameRequest.hashCode());
        assertEquals("Gamma Book", request.getItems().get(0).getBookTitle());
        assertTrue(request.toString().contains("reader@example.com"));
        assertTrue(item.toString().contains("Gamma Book"));
    }

    @Test
    void userAndBlacklistedTokenSupportGeneratedMethods() {
        LocalDateTime expiry = LocalDateTime.of(2026, 5, 7, 13, 0);
        User user = User.builder()
                .userId(9L)
                .fullName("Reader")
                .email("reader@example.com")
                .password("encoded")
                .role(Role.ADMIN)
                .verified(true)
                .otp("111111")
                .otpExpiry(expiry)
                .build();
        User sameUser = new User(9L, "Reader", "reader@example.com", "encoded",
                Role.ADMIN, true, "111111", expiry);
        BlacklistedToken token = BlacklistedToken.builder().id(3L).token("jwt-token").build();
        BlacklistedToken sameToken = new BlacklistedToken(3L, "jwt-token");

        assertEquals(user, sameUser);
        assertEquals(user.hashCode(), sameUser.hashCode());
        assertTrue(user.toString().contains("reader@example.com"));
        assertEquals(token, sameToken);
        assertEquals(token.hashCode(), sameToken.hashCode());
        assertNotEquals(Role.USER, Role.ADMIN);
        assertEquals("USER", Role.USER.name());
    }
}
