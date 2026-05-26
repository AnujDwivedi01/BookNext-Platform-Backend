package com.booknext.auth.controller;

import com.booknext.auth.dto.OrderEmailRequest;
import com.booknext.auth.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * Internal endpoint called by order-service after an order is placed.
 * No JWT needed — /auth/** is already permitAll() in SecurityConfig.
 */
@RestController
@RequestMapping("/auth/internal")
@RequiredArgsConstructor
@Slf4j
public class InternalEmailController {

    private final EmailService emailService;

    @PostMapping("/send-order-email")
    public String sendOrderEmail(@RequestBody OrderEmailRequest request) {
        log.info("📧 Received order email request → orderId={} to={}",
                request.getOrderId(), request.getUserEmail());
        emailService.sendOrderConfirmationEmail(request.getUserEmail(), request);
        return "Order confirmation email sent";
    }
}