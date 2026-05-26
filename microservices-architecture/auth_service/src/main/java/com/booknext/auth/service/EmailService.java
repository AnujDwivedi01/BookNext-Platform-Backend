package com.booknext.auth.service;

import com.booknext.auth.dto.OrderEmailRequest;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

// ✅ FIX: iText 7 correct imports (package names match iText 7.x individual jars)
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;

import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;



    // ─── OTP Email (unchanged) ────────────────────────────────────────────────
    public void sendOtpEmail(String to, String otp) {

        String subject = "BookNest Verification Code";
        String body = """
        <div style="font-family:Segoe UI; background:#f2f3f5; padding:30px">
          <div style="max-width:500px;margin:auto;background:white;padding:25px;border-radius:12px">
            <h2 style="text-align:center;color:#6C63FF;">📚 BookNest</h2>
            <p>Hello,</p>
            <p>Your OTP is:</p>
            <div style="text-align:center;margin:20px 0;">
              <span style="font-size:32px;font-weight:bold;">%s</span>
            </div>
            <p>This OTP is valid for <b>5 minutes</b>.</p>
            <hr>
            <p style="font-size:12px;color:gray;">If you didn't request this, ignore it.</p>
            <p style="text-align:center;">Regards,<br><b>Team BookNest</b></p>
          </div>
        </div>
        """.formatted(otp);

        try {
            MimeMessage message = mailSender.createMimeMessage();
            // ✅ true = multipart (required even for HTML-only; keeps helper consistent)
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(body, true);
            mailSender.send(message);
        } catch (Exception e) {
            throw new RuntimeException("Email sending failed: " + e.getMessage(), e);
        }
    }

    // ─── Order Confirmation Email with 2 PDF attachments ─────────────────────
    public void sendOrderConfirmationEmail(String to, OrderEmailRequest req) {
        try {
            // Generate both PDFs first
            byte[] orderPdf   = generateOrderConfirmationPdf(req);
            byte[] invoicePdf = generatePaymentInvoicePdf(req);

            // Build email
            MimeMessage message = mailSender.createMimeMessage();
            // ✅ true = multipart REQUIRED for attachments; "UTF-8" prevents encoding issues
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setTo(to);
            helper.setSubject("🛒 Order Confirmed – BookNest Order #" + req.getOrderId());
            helper.setText(buildOrderConfirmationHtml(req), true);   // true = HTML

            // ✅ Attach PDFs as ByteArrayResource — no temp files needed
            helper.addAttachment(
                "OrderConfirmation_#" + req.getOrderId() + ".pdf",
                new ByteArrayResource(orderPdf),
                "application/pdf"
            );
            helper.addAttachment(
                "PaymentInvoice_#" + req.getOrderId() + ".pdf",
                new ByteArrayResource(invoicePdf),
                "application/pdf"
            );

            mailSender.send(message);
            log.info("✅ Order confirmation email sent → to={} orderId={}", to, req.getOrderId());

        } catch (Exception e) {
            // Log full stack trace so you can see the real error
            log.error("❌ Order confirmation email FAILED for orderId={} to={}: {}",
                    req.getOrderId(), to, e.getMessage(), e);
            throw new RuntimeException("Order confirmation email failed: " + e.getMessage(), e);
        }
    }

    // ─── HTML Body ────────────────────────────────────────────────────────────
    private String buildOrderConfirmationHtml(OrderEmailRequest req) {
        StringBuilder itemRows = new StringBuilder();
        for (OrderEmailRequest.OrderItemInfo item : req.getItems()) {
            itemRows.append("""
                <tr>
                  <td style="padding:8px 12px;border-bottom:1px solid #f0f0f0;font-size:14px;">
                    <strong>%s</strong><br>
                    <span style="color:gray;font-size:12px;">%s</span>
                  </td>
                  <td style="padding:8px 12px;border-bottom:1px solid #f0f0f0;text-align:center;">%d</td>
                  <td style="padding:8px 12px;border-bottom:1px solid #f0f0f0;text-align:right;">&#8377;%.2f</td>
                  <td style="padding:8px 12px;border-bottom:1px solid #f0f0f0;text-align:right;">&#8377;%.2f</td>
                </tr>
            """.formatted(
                item.getBookTitle(),
                item.getBookAuthor(),
                item.getQuantity(),
                item.getPrice(),
                item.getSubtotal()
            ));
        }

        String dateStr = req.getOrderDate() != null
            ? req.getOrderDate().format(DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a"))
            : "—";

        return """
        <div style="font-family:Segoe UI,Arial,sans-serif;background:#f4f4f8;padding:30px 0;">
          <div style="max-width:620px;margin:auto;background:#fff;border-radius:14px;
                      overflow:hidden;box-shadow:0 2px 12px rgba(0,0,0,0.08);">

            <!-- Header -->
            <div style="background:linear-gradient(135deg,#6C63FF,#4a90d9);
                        padding:28px 32px;text-align:center;">
              <h1 style="color:white;margin:0;font-size:24px;letter-spacing:1px;">
                &#128218; BookNest
              </h1>
              <p style="color:rgba(255,255,255,0.9);margin:6px 0 0;font-size:15px;">
                Order Confirmed! &#10003;
              </p>
            </div>

            <!-- Body -->
            <div style="padding:28px 32px;">
              <p style="font-size:16px;color:#333;">
                Hi <strong>%s</strong>,
              </p>
              <p style="color:#555;line-height:1.7;font-size:14px;">
                Thank you for your order! We have received it and will begin processing shortly.
                Your <strong>Order Confirmation</strong> and <strong>Payment Invoice</strong>
                are attached to this email as PDF files.
              </p>

              <!-- Order meta card -->
              <div style="background:#f8f8ff;border:1px solid #ddd8ff;border-radius:10px;
                          padding:16px 20px;margin:20px 0;font-size:14px;">
                <table style="width:100%%;border-collapse:collapse;">
                  <tr>
                    <td style="color:#888;padding-bottom:6px;">Order ID</td>
                    <td style="color:#333;font-weight:700;text-align:right;
                               padding-bottom:6px;">#%d</td>
                  </tr>
                  <tr>
                    <td style="color:#888;padding-bottom:6px;">Order Date</td>
                    <td style="color:#333;text-align:right;padding-bottom:6px;">%s</td>
                  </tr>
                  <tr>
                    <td style="color:#888;padding-bottom:6px;">Payment Method</td>
                    <td style="color:#333;text-align:right;padding-bottom:6px;">%s</td>
                  </tr>
                  <tr>
                    <td style="color:#888;">Status</td>
                    <td style="text-align:right;">
                      <span style="background:#d4edda;color:#155724;
                                   padding:3px 10px;border-radius:20px;
                                   font-size:12px;font-weight:700;">
                        PLACED
                      </span>
                    </td>
                  </tr>
                </table>
              </div>

              <!-- Items table -->
              <h3 style="color:#4a4a8a;margin:24px 0 10px;font-size:15px;">
                &#128218; Books Ordered
              </h3>
              <table style="width:100%%;border-collapse:collapse;font-size:14px;">
                <thead>
                  <tr style="background:#6C63FF;color:white;">
                    <th style="padding:10px 12px;text-align:left;">Book / Author</th>
                    <th style="padding:10px 12px;text-align:center;">Qty</th>
                    <th style="padding:10px 12px;text-align:right;">Price</th>
                    <th style="padding:10px 12px;text-align:right;">Subtotal</th>
                  </tr>
                </thead>
                <tbody>
                  %s
                  <tr style="background:#f8f8ff;">
                    <td colspan="3"
                        style="padding:12px;font-weight:700;color:#333;
                               text-align:right;font-size:14px;">
                      Total Amount
                    </td>
                    <td style="padding:12px;font-weight:700;color:#6C63FF;
                               text-align:right;font-size:16px;">
                      &#8377;%.2f
                    </td>
                  </tr>
                </tbody>
              </table>

              <!-- Delivery address -->
              <h3 style="color:#4a4a8a;margin:24px 0 10px;font-size:15px;">
                &#127968; Delivery Address
              </h3>
              <div style="background:#f8f8ff;border-radius:8px;padding:14px 18px;
                          font-size:14px;color:#555;line-height:1.9;">
                <strong>%s</strong><br>
                %s<br>
                %s, %s &ndash; %s<br>
                Ph: %s
              </div>
            </div>

            <!-- Footer -->
            <div style="background:#f4f4f8;padding:18px 32px;
                        text-align:center;border-top:1px solid #eee;">
              <p style="color:#888;font-size:13px;margin:0;">
                Happy Reading! &#128214; &nbsp;|&nbsp;
                <strong style="color:#6C63FF;">Team BookNest</strong>
              </p>
            </div>
          </div>
        </div>
        """.formatted(
            req.getFullName(),
            req.getOrderId(),
            dateStr,
            formatPaymentMode(req.getModeOfPayment()),
            itemRows.toString(),
            req.getTotalAmount(),
            req.getFullName(),
            req.getFlatNumber(),
            req.getCity(), req.getState(), req.getPincode(),
            req.getMobileNumber()
        );
    }

    // ─── PDF 1: Order Confirmation ────────────────────────────────────────────
    private byte[] generateOrderConfirmationPdf(OrderEmailRequest req) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();

        // ✅ PdfWriter takes OutputStream directly — no file path needed
        PdfWriter   writer = new PdfWriter(baos);
        PdfDocument pdf    = new PdfDocument(writer);
        Document    doc    = new Document(pdf);

        DeviceRgb purple  = new DeviceRgb(108, 99, 255);
        DeviceRgb lightBg = new DeviceRgb(248, 248, 255);
        DeviceRgb gray    = new DeviceRgb(110, 110, 110);

        String dateStr = req.getOrderDate() != null
            ? req.getOrderDate().format(DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a"))
            : "—";

        // Title
        doc.add(new Paragraph("BookNest — Order Confirmation")
            .setFontSize(20).setBold().setFontColor(purple)
            .setTextAlignment(TextAlignment.CENTER).setMarginBottom(2));
        doc.add(new Paragraph("Order Date: " + dateStr)
            .setFontSize(10).setFontColor(gray)
            .setTextAlignment(TextAlignment.CENTER).setMarginBottom(16));

        // Order details box
        Table infoTable = new Table(UnitValue.createPercentArray(new float[]{1, 1}))
            .setWidth(UnitValue.createPercentValue(100)).setMarginBottom(14);
        addInfoRow(infoTable, "Order ID",       "#" + req.getOrderId(), purple, lightBg);
        addInfoRow(infoTable, "Customer Name",  req.getFullName(),       purple, lightBg);
        addInfoRow(infoTable, "Mobile",         req.getMobileNumber(),   purple, lightBg);
        addInfoRow(infoTable, "Payment Method", formatPaymentMode(req.getModeOfPayment()), purple, lightBg);
        addInfoRow(infoTable, "Order Status",   "PLACED",               purple, lightBg);
        doc.add(infoTable);

        // Delivery address
        doc.add(new Paragraph("Delivery Address")
            .setFontSize(13).setBold().setFontColor(purple).setMarginBottom(6));
        doc.add(new Paragraph(
                req.getFullName() + "\n" +
                req.getFlatNumber() + "\n" +
                req.getCity() + ", " + req.getState() + " - " + req.getPincode())
            .setFontSize(11)
            .setBackgroundColor(lightBg)
            .setPadding(10)
            .setMarginBottom(14));

        // Items table
        doc.add(new Paragraph("Books Ordered")
            .setFontSize(13).setBold().setFontColor(purple).setMarginBottom(6));

        Table itemsTable = new Table(UnitValue.createPercentArray(new float[]{4, 1, 1.5f, 1.5f}))
            .setWidth(UnitValue.createPercentValue(100)).setMarginBottom(8);

        // Header row
        for (String h : new String[]{"Book / Author", "Qty", "Price (Rs.)", "Subtotal (Rs.)"}) {
            itemsTable.addHeaderCell(
                new Cell().add(new Paragraph(h).setBold().setFontColor(ColorConstants.WHITE).setFontSize(10))
                    .setBackgroundColor(purple).setPadding(7).setBorder(null));
        }

        for (OrderEmailRequest.OrderItemInfo item : req.getItems()) {
            itemsTable.addCell(
                new Cell()
                    .add(new Paragraph(item.getBookTitle()).setBold().setFontSize(10))
                    .add(new Paragraph(item.getBookAuthor()).setFontSize(9).setFontColor(gray))
                    .setPadding(7).setBorder(new SolidBorder(lightBg, 1)));

            itemsTable.addCell(
                new Cell().add(new Paragraph(String.valueOf(item.getQuantity()))
                    .setTextAlignment(TextAlignment.CENTER).setFontSize(10))
                    .setPadding(7).setBorder(new SolidBorder(lightBg, 1)));

            itemsTable.addCell(
                new Cell().add(new Paragraph(String.format("%.2f", item.getPrice()))
                    .setTextAlignment(TextAlignment.RIGHT).setFontSize(10))
                    .setPadding(7).setBorder(new SolidBorder(lightBg, 1)));

            itemsTable.addCell(
                new Cell().add(new Paragraph(String.format("%.2f", item.getSubtotal()))
                    .setTextAlignment(TextAlignment.RIGHT).setFontSize(10))
                    .setPadding(7).setBorder(new SolidBorder(lightBg, 1)));
        }
        doc.add(itemsTable);

        // Total amount
        doc.add(new Paragraph("Total Amount:  Rs. " + String.format("%.2f", req.getTotalAmount()))
            .setFontSize(14).setBold().setFontColor(purple)
            .setTextAlignment(TextAlignment.RIGHT)
            .setBackgroundColor(lightBg).setPadding(8).setMarginBottom(20));

        doc.add(new Paragraph("Thank you for shopping with BookNest! Happy Reading.")
            .setFontSize(11).setFontColor(gray).setTextAlignment(TextAlignment.CENTER));

        doc.close();
        return baos.toByteArray();
    }

    // ─── PDF 2: Payment Invoice ───────────────────────────────────────────────
    private byte[] generatePaymentInvoicePdf(OrderEmailRequest req) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();

        PdfWriter   writer = new PdfWriter(baos);
        PdfDocument pdf    = new PdfDocument(writer);
        Document    doc    = new Document(pdf);

        DeviceRgb purple  = new DeviceRgb(108, 99, 255);
        DeviceRgb lightBg = new DeviceRgb(248, 248, 255);
        DeviceRgb gray    = new DeviceRgb(110, 110, 110);
        DeviceRgb green   = new DeviceRgb(40, 167, 69);

        String dateStr = req.getOrderDate() != null
            ? req.getOrderDate().format(DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a"))
            : "—";
        int year = req.getOrderDate() != null ? req.getOrderDate().getYear() : 2025;
        String invoiceNo = "INV-" + req.getOrderId() + "-" + year;

        // Header
        doc.add(new Paragraph("BookNest")
            .setFontSize(22).setBold().setFontColor(purple)
            .setTextAlignment(TextAlignment.CENTER).setMarginBottom(2));
        doc.add(new Paragraph("PAYMENT INVOICE")
            .setFontSize(16).setBold()
            .setTextAlignment(TextAlignment.CENTER).setMarginBottom(4));
        doc.add(new Paragraph("Invoice No: " + invoiceNo + "   |   Date: " + dateStr)
            .setFontSize(10).setFontColor(gray)
            .setTextAlignment(TextAlignment.CENTER).setMarginBottom(18));

        // Billed To / Payment Info side by side
        Table headerTable = new Table(UnitValue.createPercentArray(new float[]{1, 1}))
            .setWidth(UnitValue.createPercentValue(100)).setMarginBottom(16);

        Cell billTo = new Cell().setPadding(10).setBackgroundColor(lightBg).setBorder(null);
        billTo.add(new Paragraph("Billed To:").setBold().setFontSize(11).setFontColor(purple));
        billTo.add(new Paragraph(req.getFullName()).setFontSize(11).setMarginTop(4));
        billTo.add(new Paragraph(req.getFlatNumber()).setFontSize(10).setFontColor(gray));
        billTo.add(new Paragraph(req.getCity() + ", " + req.getState() + " - " + req.getPincode())
            .setFontSize(10).setFontColor(gray));
        billTo.add(new Paragraph("Ph: " + req.getMobileNumber()).setFontSize(10).setFontColor(gray));
        headerTable.addCell(billTo);

        Cell payCell = new Cell().setPadding(10).setBackgroundColor(lightBg).setBorder(null);
        payCell.add(new Paragraph("Payment Details:").setBold().setFontSize(11).setFontColor(purple));
        payCell.add(new Paragraph("Method: " + formatPaymentMode(req.getModeOfPayment()))
            .setFontSize(10).setMarginTop(4));
        payCell.add(new Paragraph("Status: PAID").setFontSize(10).setFontColor(green).setBold());
        payCell.add(new Paragraph("Order Ref: #" + req.getOrderId()).setFontSize(10).setFontColor(gray));
        headerTable.addCell(payCell);
        doc.add(headerTable);

        // Line items
        doc.add(new Paragraph("Invoice Details")
            .setFontSize(13).setBold().setFontColor(purple).setMarginBottom(8));

        Table lineItems = new Table(UnitValue.createPercentArray(new float[]{0.6f, 3.5f, 1.5f, 0.8f, 1.5f}))
            .setWidth(UnitValue.createPercentValue(100)).setMarginBottom(10);

        for (String h : new String[]{"S.No", "Description", "Unit Price (Rs.)", "Qty", "Total (Rs.)"}) {
            lineItems.addHeaderCell(
                new Cell().add(new Paragraph(h).setBold().setFontColor(ColorConstants.WHITE).setFontSize(9))
                    .setBackgroundColor(purple).setPadding(7).setBorder(null));
        }

        int sno = 1;
        for (OrderEmailRequest.OrderItemInfo item : req.getItems()) {
            lineItems.addCell(new Cell().add(new Paragraph(String.valueOf(sno++))
                .setTextAlignment(TextAlignment.CENTER).setFontSize(10))
                .setPadding(7).setBorder(new SolidBorder(lightBg, 1)));

            lineItems.addCell(new Cell()
                .add(new Paragraph(item.getBookTitle()).setBold().setFontSize(10))
                .add(new Paragraph("Author: " + item.getBookAuthor()).setFontSize(9).setFontColor(gray))
                .setPadding(7).setBorder(new SolidBorder(lightBg, 1)));

            lineItems.addCell(new Cell().add(new Paragraph(String.format("%.2f", item.getPrice()))
                .setTextAlignment(TextAlignment.RIGHT).setFontSize(10))
                .setPadding(7).setBorder(new SolidBorder(lightBg, 1)));

            lineItems.addCell(new Cell().add(new Paragraph(String.valueOf(item.getQuantity()))
                .setTextAlignment(TextAlignment.CENTER).setFontSize(10))
                .setPadding(7).setBorder(new SolidBorder(lightBg, 1)));

            lineItems.addCell(new Cell().add(new Paragraph(String.format("%.2f", item.getSubtotal()))
                .setTextAlignment(TextAlignment.RIGHT).setFontSize(10))
                .setPadding(7).setBorder(new SolidBorder(lightBg, 1)));
        }
        doc.add(lineItems);

        // Totals
        Table totals = new Table(UnitValue.createPercentArray(new float[]{3, 1.5f}))
            .setWidth(UnitValue.createPercentValue(100)).setMarginBottom(20);

        addTotalRow(totals, "Subtotal",  String.format("Rs. %.2f", req.getTotalAmount()), lightBg, gray);
        addTotalRow(totals, "Shipping",  "FREE",   lightBg, gray);
        addTotalRow(totals, "Discount",  "Rs. 0.00", lightBg, gray);

        // Grand total row in purple
        totals.addCell(new Cell()
            .add(new Paragraph("Grand Total").setBold().setFontColor(ColorConstants.WHITE).setFontSize(13))
            .setBackgroundColor(purple).setPadding(10).setTextAlignment(TextAlignment.RIGHT).setBorder(null));
        totals.addCell(new Cell()
            .add(new Paragraph(String.format("Rs. %.2f", req.getTotalAmount()))
                .setBold().setFontColor(ColorConstants.WHITE).setFontSize(13))
            .setBackgroundColor(purple).setPadding(10).setTextAlignment(TextAlignment.RIGHT).setBorder(null));
        doc.add(totals);

        doc.add(new Paragraph("This is a system-generated invoice. No signature required.")
            .setFontSize(9).setFontColor(gray).setTextAlignment(TextAlignment.CENTER));
        doc.add(new Paragraph("Thank you for choosing BookNest!")
            .setFontSize(11).setBold().setFontColor(purple).setTextAlignment(TextAlignment.CENTER));

        doc.close();
        return baos.toByteArray();
    }

    // ─── Shared helpers ───────────────────────────────────────────────────────

    private void addInfoRow(Table t, String label, String value,
                            DeviceRgb purple, DeviceRgb lightBg) {
        t.addCell(new Cell()
            .add(new Paragraph(label).setBold().setFontSize(10).setFontColor(purple))
            .setBackgroundColor(lightBg).setPadding(7).setBorder(null));
        t.addCell(new Cell()
            .add(new Paragraph(value).setFontSize(10))
            .setPadding(7).setBorder(null));
    }

    private void addTotalRow(Table t, String label, String value,
                             DeviceRgb lightBg, DeviceRgb gray) {
        t.addCell(new Cell()
            .add(new Paragraph(label).setFontColor(gray).setFontSize(10)
                .setTextAlignment(TextAlignment.RIGHT))
            .setBackgroundColor(lightBg).setPadding(8).setBorder(null));
        t.addCell(new Cell()
            .add(new Paragraph(value).setFontSize(10).setTextAlignment(TextAlignment.RIGHT))
            .setBackgroundColor(lightBg).setPadding(8).setBorder(null));
    }

    private String formatPaymentMode(String mode) {
        if (mode == null) return "Unknown";
        return switch (mode.toUpperCase()) {
            case "COD"         -> "Cash on Delivery";
            case "WALLET"      -> "Wallet";
            case "UPI"         -> "UPI (Razorpay)";
            case "CREDIT_CARD" -> "Credit Card (Razorpay)";
            case "DEBIT_CARD"  -> "Debit Card (Razorpay)";
            case "NET_BANKING" -> "Net Banking (Razorpay)";
            default            -> mode;
        };
    }
}