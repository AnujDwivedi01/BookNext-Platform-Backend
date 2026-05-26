package com.booknext.auth.controller;

import com.booknext.auth.dto.OrderEmailRequest;
import com.booknext.auth.service.EmailService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class InternalEmailControllerTest {

    @Mock
    private EmailService emailService;

    @InjectMocks
    private InternalEmailController internalEmailController;

    @Test
    void sendOrderEmailDelegatesToEmailService() {
        OrderEmailRequest request = OrderEmailRequest.builder()
                .orderId(101L)
                .userEmail("buyer@example.com")
                .build();

        String result = internalEmailController.sendOrderEmail(request);

        assertEquals("Order confirmation email sent", result);
        verify(emailService).sendOrderConfirmationEmail("buyer@example.com", request);
    }
}
