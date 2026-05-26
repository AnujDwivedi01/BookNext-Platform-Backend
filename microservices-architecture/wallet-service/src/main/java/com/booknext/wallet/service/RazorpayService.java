package com.booknext.wallet.service;

import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Utils;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
@Slf4j
public class RazorpayService {

    @Value("${razorpay.key-id}")
    private String keyId;

    @Value("${razorpay.key-secret}")
    private String keySecret;

    // ── Create Razorpay Order ─────────────────────────────────────────────────
    /**
     * Creates an order on Razorpay's server.
     * Returns orderId, amount, currency, keyId — all needed by the frontend popup.
     *
     * @param amount  Amount in RUPEES (e.g. 500.0)
     * @param userId  For receipt reference
     */
    public Map<String, Object> createOrder(Double amount, Long userId) {
        try {
            RazorpayClient client = new RazorpayClient(keyId, keySecret);

            // Razorpay requires amount in PAISE (1 rupee = 100 paise)
            int amountInPaise = (int) (amount * 100);

            JSONObject orderRequest = new JSONObject();
            orderRequest.put("amount",   amountInPaise);
            orderRequest.put("currency", "INR");
            orderRequest.put("receipt",  "booknest_user_" + userId + "_" + System.currentTimeMillis());
            orderRequest.put("payment_capture", 1); // auto-capture payment

            Order order = client.orders.create(orderRequest);

            Map<String, Object> response = new HashMap<>();
            response.put("orderId",  order.get("id"));          // rzp_order_xxx
            response.put("amount",   amountInPaise);
            response.put("currency", "INR");
            response.put("keyId",    keyId);                    // sent to frontend for popup

            log.info("Razorpay order created: orderId={} amount=₹{}", order.get("id"), amount);
            return response;

        } catch (RazorpayException e) {
            log.error("Razorpay order creation failed: {}", e.getMessage());
            throw new RuntimeException("Failed to create Razorpay order: " + e.getMessage());
        }
    }

    // ── Verify Razorpay Signature ─────────────────────────────────────────────
    /**
     * Verifies the HMAC-SHA256 signature that Razorpay sends after payment.
     * This is the security step — never skip this.
     *
     * Signature = HMAC_SHA256(razorpayOrderId + "|" + razorpayPaymentId, keySecret)
     *
     * @throws RuntimeException if signature is invalid (tampered / fake payment)
     */
    public void verifySignature(String razorpayOrderId,
                                String razorpayPaymentId,
                                String razorpaySignature) {
        try {
            JSONObject attributes = new JSONObject();
            attributes.put("razorpay_order_id",   razorpayOrderId);
            attributes.put("razorpay_payment_id", razorpayPaymentId);
            attributes.put("razorpay_signature",  razorpaySignature);

            boolean isValid = Utils.verifyPaymentSignature(attributes, keySecret);

            if (!isValid) {
                log.error("❌ Razorpay signature verification FAILED for orderId={}",
                        razorpayOrderId);
                throw new RuntimeException(
                        "Payment verification failed. Invalid signature.");
            }

            log.info("✅ Razorpay signature verified for orderId={} paymentId={}",
                    razorpayOrderId, razorpayPaymentId);

        } catch (RazorpayException e) {
            log.error("Razorpay signature verification error: {}", e.getMessage());
            throw new RuntimeException("Payment verification error: " + e.getMessage());
        }
    }
}