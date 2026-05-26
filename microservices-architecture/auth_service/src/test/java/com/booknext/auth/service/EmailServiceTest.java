package com.booknext.auth.service;

import com.booknext.auth.dto.OrderEmailRequest;

import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    @Mock
    private JavaMailSender mailSender;

    private EmailService emailService;

    @BeforeEach
    void setUp() {
        emailService = new EmailService(mailSender);
    }

    @Test
    void sendOtpEmailBuildsAndSendsHtmlMail() throws Exception {
        MimeMessage message = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(message);

        emailService.sendOtpEmail("reader@example.com", "654321");

        verify(mailSender).send(message);
        assertEquals("BookNest Verification Code", message.getSubject());
        assertEquals("reader@example.com", message.getAllRecipients()[0].toString());
        MimeMultipart multipart = (MimeMultipart) message.getContent();
        assertEquals(1, multipart.getCount());
    }

    @Test
    void sendOtpEmailWrapsSendFailures() {
        MimeMessage message = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(message);
        doThrow(new MailSendException("SMTP down")).when(mailSender).send(any(MimeMessage.class));

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> emailService.sendOtpEmail("reader@example.com", "654321"));

        assertTrue(exception.getMessage().contains("Email sending failed"));
    }

    @Test
    void sendOrderConfirmationEmailSendsHtmlAndTwoPdfAttachments() throws Exception {
        MimeMessage message = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(message);

        OrderEmailRequest request = sampleRequest("UPI", LocalDateTime.of(2026, 5, 7, 11, 30));
        emailService.sendOrderConfirmationEmail(request.getUserEmail(), request);

        verify(mailSender).send(message);
        assertTrue(message.getSubject().contains("BookNest Order #101"));

        MimeMultipart multipart = (MimeMultipart) message.getContent();
        assertEquals(3, multipart.getCount());

        assertEquals("OrderConfirmation_#101.pdf", multipart.getBodyPart(1).getFileName());
        assertEquals("PaymentInvoice_#101.pdf", multipart.getBodyPart(2).getFileName());
    }

    @Test
    void sendOrderConfirmationEmailHandlesNullDateAndPaymentMode() throws Exception {
        MimeMessage message = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(message);

        OrderEmailRequest request = sampleRequest(null, null);
        emailService.sendOrderConfirmationEmail(request.getUserEmail(), request);

        verify(mailSender).send(message);
        MimeMultipart multipart = (MimeMultipart) message.getContent();
        assertEquals(3, multipart.getCount());
    }

    @Test
    void sendOrderConfirmationEmailWrapsFailures() {
        MimeMessage message = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(message);
        doThrow(new MailSendException("mail error")).when(mailSender).send(any(MimeMessage.class));

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> emailService.sendOrderConfirmationEmail("buyer@example.com",
                        sampleRequest("COD", LocalDateTime.of(2026, 5, 7, 11, 30))));

        assertTrue(exception.getMessage().contains("Order confirmation email failed"));
    }

    @Test
    void privateHtmlAndPdfBuildersProduceExpectedArtifacts() {
        OrderEmailRequest request = sampleRequest("COD", LocalDateTime.of(2026, 5, 7, 11, 30));

        String html = ReflectionTestUtils.invokeMethod(emailService, "buildOrderConfirmationHtml", request);
        byte[] orderPdf = ReflectionTestUtils.invokeMethod(emailService, "generateOrderConfirmationPdf", request);
        byte[] invoicePdf = ReflectionTestUtils.invokeMethod(emailService, "generatePaymentInvoicePdf", request);

        assertNotNull(html);
        assertTrue(html.contains("Cash on Delivery"));
        assertTrue(html.contains("Alpha Book"));
        assertArrayEquals("%PDF".getBytes(StandardCharsets.ISO_8859_1),
                new byte[]{orderPdf[0], orderPdf[1], orderPdf[2], orderPdf[3]});
        assertArrayEquals("%PDF".getBytes(StandardCharsets.ISO_8859_1),
                new byte[]{invoicePdf[0], invoicePdf[1], invoicePdf[2], invoicePdf[3]});
    }

    @Test
    void privateHtmlBuilderHandlesNullDateAndPaymentMode() {
        OrderEmailRequest request = sampleRequest(null, null);

        String html = ReflectionTestUtils.invokeMethod(emailService, "buildOrderConfirmationHtml", request);

        assertNotNull(html);
        assertTrue(html.contains("Unknown"));
        assertTrue(html.contains("Order Date"));
        assertTrue(html.contains("—"));
    }

    @ParameterizedTest
    @CsvSource({
            "COD,Cash on Delivery",
            "WALLET,Wallet",
            "UPI,UPI (Razorpay)",
            "CREDIT_CARD,Credit Card (Razorpay)",
            "DEBIT_CARD,Debit Card (Razorpay)",
            "NET_BANKING,Net Banking (Razorpay)",
            "SOMETHING,SOMETHING"
    })
    void formatPaymentModeCoversAllNamedBranches(String mode, String expected) {
        String actual = ReflectionTestUtils.invokeMethod(emailService, "formatPaymentMode", mode);

        assertEquals(expected, actual);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "cash"})
    void formatPaymentModeHandlesNullAndFreeformValues(String mode) {
        String actual = ReflectionTestUtils.invokeMethod(emailService, "formatPaymentMode", mode);

        if (mode == null) {
            assertEquals("Unknown", actual);
        } else {
            assertEquals(mode, actual);
        }
    }

    private OrderEmailRequest sampleRequest(String modeOfPayment, LocalDateTime orderDate) {
        return OrderEmailRequest.builder()
                .orderId(101L)
                .fullName("Reader One")
                .mobileNumber("9876543210")
                .flatNumber("221B Baker Street")
                .city("Lucknow")
                .pincode("226001")
                .state("Uttar Pradesh")
                .modeOfPayment(modeOfPayment)
                .totalAmount(799.50)
                .orderDate(orderDate)
                .userEmail("buyer@example.com")
                .items(List.of(
                        OrderEmailRequest.OrderItemInfo.builder()
                                .bookId(1L)
                                .bookTitle("Alpha Book")
                                .bookAuthor("Author A")
                                .price(299.75)
                                .quantity(1)
                                .subtotal(299.75)
                                .build(),
                        OrderEmailRequest.OrderItemInfo.builder()
                                .bookId(2L)
                                .bookTitle("Beta Book")
                                .bookAuthor("Author B")
                                .price(249.875)
                                .quantity(2)
                                .subtotal(499.75)
                                .build()
                ))
                .build();
    }
}
