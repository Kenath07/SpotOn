package com.SpotOn.service;

import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Div;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import com.SpotOn.model.Payment;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class PaymentPdfService {

    @Autowired
    private PaymentService paymentService;

    // Brand colors (matching ParkingLotPdfService)
    private static final DeviceRgb PRIMARY_COLOR = new DeviceRgb(0, 123, 255);
    private static final DeviceRgb SECONDARY_COLOR = new DeviceRgb(73, 80, 87);
    private static final DeviceRgb SUCCESS_COLOR = new DeviceRgb(40, 167, 69);
    private static final DeviceRgb WARNING_COLOR = new DeviceRgb(255, 193, 7);
    private static final DeviceRgb DANGER_COLOR = new DeviceRgb(220, 53, 69);
    private static final DeviceRgb INFO_COLOR = new DeviceRgb(23, 162, 184);
    private static final DeviceRgb LIGHT_BG = new DeviceRgb(248, 249, 250);
    private static final DeviceRgb BORDER_COLOR = new DeviceRgb(233, 236, 239);
    private static final DeviceRgb WHITE = new DeviceRgb(255, 255, 255);
    private static final DeviceRgb DARK_TEXT = new DeviceRgb(33, 37, 41);
    private static final DeviceRgb MUTED_TEXT = new DeviceRgb(108, 117, 125);
    private static final DeviceRgb PURPLE_COLOR = new DeviceRgb(111, 66, 193);

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("MMM dd, yyyy hh:mm a");
    private static final DateTimeFormatter DATE_ONLY_FORMAT = DateTimeFormatter.ofPattern("MMM dd, yyyy");
    private static final DateTimeFormatter FILENAME_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    // ==================== SINGLE TRANSACTION PDF ====================

    /**
     * Generate a detailed receipt/invoice PDF for a single payment transaction
     */
    public byte[] generateSingleTransactionPdf(Long paymentId) {
        try {
            Payment payment = paymentService.getPaymentById(paymentId);

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            PdfWriter writer = new PdfWriter(baos);
            PdfDocument pdfDoc = new PdfDocument(writer);
            Document document = new Document(pdfDoc, PageSize.A4);
            document.setMargins(40, 40, 40, 40);

            // Header
            addReportHeader(document, "Payment Receipt", "Transaction Invoice #" + payment.getTransactionId());

            // Payment status banner
            addStatusBanner(document, payment);

            // Transaction details card
            addTransactionDetailsCard(document, payment);

            // Reservation details card
            addReservationDetailsCard(document, payment);

            // Amount breakdown
            addAmountBreakdown(document, payment);

            // Footer
            addReportFooter(document);

            document.close();
            return baos.toByteArray();

        } catch (Exception e) {
            throw new RuntimeException("Failed to generate Transaction PDF: " + e.getMessage(), e);
        }
    }

    // ==================== MULTI-PAYMENT REPORT PDFs ====================

    /**
     * Generate PDF for today's payments
     */
    public byte[] generateDailyPaymentsPdf() {
        List<Payment> payments = paymentService.getTodaysPayments();
        LocalDateTime now = LocalDateTime.now();
        String dateStr = now.format(DATE_ONLY_FORMAT);
        return generatePaymentListPdf(payments,
                "Daily Payment Report",
                "All payment transactions for " + dateStr,
                now.toLocalDate().atStartOfDay(), now);
    }

    /**
     * Generate PDF for this week's payments
     */
    public byte[] generateWeeklyPaymentsPdf() {
        List<Payment> payments = paymentService.getThisWeekPayments();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startOfWeek = now.toLocalDate().with(java.time.DayOfWeek.MONDAY).atStartOfDay();
        return generatePaymentListPdf(payments,
                "Weekly Payment Report",
                "Payment transactions from " + startOfWeek.format(DATE_ONLY_FORMAT) + " to " + now.format(DATE_ONLY_FORMAT),
                startOfWeek, now);
    }

    /**
     * Generate PDF for this month's payments
     */
    public byte[] generateMonthlyPaymentsPdf() {
        List<Payment> payments = paymentService.getThisMonthPayments();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startOfMonth = now.toLocalDate().withDayOfMonth(1).atStartOfDay();
        return generatePaymentListPdf(payments,
                "Monthly Payment Report",
                "Payment transactions for " + now.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                startOfMonth, now);
    }

    /**
     * Generate PDF for a custom date range
     */
    public byte[] generateCustomDateRangePaymentsPdf(LocalDateTime startDate, LocalDateTime endDate) {
        List<Payment> payments = paymentService.getPaymentsByDateRange(startDate, endDate);
        return generatePaymentListPdf(payments,
                "Custom Period Payment Report",
                "Payment transactions from " + startDate.format(DATE_ONLY_FORMAT) + " to " + endDate.format(DATE_ONLY_FORMAT),
                startDate, endDate);
    }

    /**
     * Generate PDF for all payments
     */
    public byte[] generateAllPaymentsPdf() {
        List<Payment> payments = paymentService.getAllPayments();
        return generatePaymentListPdf(payments,
                "Complete Payment History Report",
                "All payment transactions in the SpotOn system",
                null, null);
    }

    // ==================== CORE REPORT GENERATOR ====================

    private byte[] generatePaymentListPdf(List<Payment> payments, String title, String subtitle,
                                           LocalDateTime startDate, LocalDateTime endDate) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            PdfWriter writer = new PdfWriter(baos);
            PdfDocument pdfDoc = new PdfDocument(writer);
            Document document = new Document(pdfDoc, PageSize.A4.rotate()); // landscape for more columns
            document.setMargins(30, 30, 30, 30);

            // Header
            addReportHeader(document, title, subtitle);

            // Summary statistics
            addPaymentSummaryStats(document, payments, startDate, endDate);

            // Payment status breakdown
            addPaymentStatusBreakdown(document, payments);

            // Payments table
            addPaymentsTable(document, payments);

            // Footer
            addReportFooter(document);

            document.close();
            return baos.toByteArray();

        } catch (Exception e) {
            throw new RuntimeException("Failed to generate Payment Report PDF: " + e.getMessage(), e);
        }
    }

    // ==================== HEADER & FOOTER ====================

    private void addReportHeader(Document document, String title, String subtitle) {
        // Top accent bar
        Div accentBar = new Div()
                .setBackgroundColor(PRIMARY_COLOR)
                .setHeight(4)
                .setWidth(UnitValue.createPercentValue(100))
                .setMarginBottom(20);
        document.add(accentBar);

        // Logo / Brand area
        Table headerTable = new Table(UnitValue.createPercentArray(new float[]{60, 40}))
                .useAllAvailableWidth()
                .setMarginBottom(5);

        // Left side - Brand
        Cell brandCell = new Cell().setBorder(Border.NO_BORDER);
        brandCell.add(new Paragraph("SpotOn")
                .setFontSize(28)
                .setBold()
                .setFontColor(PRIMARY_COLOR)
                .setMarginBottom(2));
        brandCell.add(new Paragraph("Finance Management System")
                .setFontSize(10)
                .setFontColor(MUTED_TEXT));
        headerTable.addCell(brandCell);

        // Right side - Report info
        Cell infoCell = new Cell().setBorder(Border.NO_BORDER)
                .setTextAlignment(TextAlignment.RIGHT);
        infoCell.add(new Paragraph("PAYMENT REPORT")
                .setFontSize(10)
                .setBold()
                .setFontColor(MUTED_TEXT)
                .setMarginBottom(2));
        infoCell.add(new Paragraph(LocalDateTime.now().format(DATE_FORMAT))
                .setFontSize(9)
                .setFontColor(MUTED_TEXT));
        headerTable.addCell(infoCell);

        document.add(headerTable);

        // Divider
        addDivider(document);

        // Title section
        document.add(new Paragraph(title)
                .setFontSize(20)
                .setBold()
                .setFontColor(DARK_TEXT)
                .setMarginBottom(4));
        document.add(new Paragraph(subtitle)
                .setFontSize(11)
                .setFontColor(MUTED_TEXT)
                .setMarginBottom(20));
    }

    private void addReportFooter(Document document) {
        addDivider(document);

        Table footerTable = new Table(UnitValue.createPercentArray(new float[]{50, 50}))
                .useAllAvailableWidth()
                .setMarginTop(10);

        Cell leftFooter = new Cell().setBorder(Border.NO_BORDER);
        leftFooter.add(new Paragraph("SpotOn - Finance Management System")
                .setFontSize(8)
                .setFontColor(MUTED_TEXT));
        leftFooter.add(new Paragraph("This is an auto-generated financial report. For official records only.")
                .setFontSize(7)
                .setFontColor(MUTED_TEXT));
        footerTable.addCell(leftFooter);

        Cell rightFooter = new Cell().setBorder(Border.NO_BORDER)
                .setTextAlignment(TextAlignment.RIGHT);
        rightFooter.add(new Paragraph("Generated: " + LocalDateTime.now().format(DATE_FORMAT))
                .setFontSize(8)
                .setFontColor(MUTED_TEXT));
        rightFooter.add(new Paragraph("\u00A9 " + LocalDateTime.now().getYear() + " SpotOn. All rights reserved.")
                .setFontSize(7)
                .setFontColor(MUTED_TEXT));
        footerTable.addCell(rightFooter);

        document.add(footerTable);
    }

    private void addDivider(Document document) {
        Div divider = new Div()
                .setBackgroundColor(BORDER_COLOR)
                .setHeight(1)
                .setWidth(UnitValue.createPercentValue(100))
                .setMarginTop(10)
                .setMarginBottom(10);
        document.add(divider);
    }

    // ==================== SINGLE TRANSACTION COMPONENTS ====================

    private void addStatusBanner(Document document, Payment payment) {
        DeviceRgb statusColor = getPaymentStatusColor(payment.getPaymentStatus());
        String statusText = payment.getPaymentStatus().getDisplayName();

        Table bannerTable = new Table(UnitValue.createPercentArray(new float[]{100}))
                .useAllAvailableWidth()
                .setMarginBottom(20);

        Cell bannerCell = new Cell()
                .setBackgroundColor(statusColor)
                .setPadding(12)
                .setBorder(Border.NO_BORDER)
                .setTextAlignment(TextAlignment.CENTER);
        bannerCell.add(new Paragraph("Payment Status: " + statusText.toUpperCase())
                .setFontSize(14)
                .setBold()
                .setFontColor(WHITE));
        bannerTable.addCell(bannerCell);

        document.add(bannerTable);
    }

    private void addTransactionDetailsCard(Document document, Payment payment) {
        document.add(new Paragraph("Transaction Details")
                .setFontSize(14)
                .setBold()
                .setFontColor(SECONDARY_COLOR)
                .setMarginBottom(10));

        Table detailTable = new Table(UnitValue.createPercentArray(new float[]{50, 50}))
                .useAllAvailableWidth()
                .setBorder(new SolidBorder(BORDER_COLOR, 1))
                .setMarginBottom(20);

        // Left column
        Cell leftCol = new Cell().setBorder(Border.NO_BORDER).setPadding(16);
        addDetailRow(leftCol, "Payment Code", payment.getPaymentCode());
        addDetailRow(leftCol, "Transaction ID", payment.getTransactionId() != null ? payment.getTransactionId() : "N/A");
        addDetailRow(leftCol, "Payment Method", payment.getPaymentMethod() != null ? payment.getPaymentMethod().getDisplayName() : "N/A");
        addDetailRow(leftCol, "Status", payment.getPaymentStatus().getDisplayName());
        detailTable.addCell(leftCol);

        // Right column
        Cell rightCol = new Cell().setBorder(Border.NO_BORDER).setPadding(16);
        addDetailRow(rightCol, "Customer", payment.getUser() != null ? payment.getUser().getFullName() : "N/A");
        addDetailRow(rightCol, "Email", payment.getUser() != null ? payment.getUser().getEmail() : "N/A");
        addDetailRow(rightCol, "Created", payment.getCreatedAt() != null ? payment.getCreatedAt().format(DATE_FORMAT) : "N/A");
        addDetailRow(rightCol, "Processed", payment.getPaymentProcessedAt() != null ? payment.getPaymentProcessedAt().format(DATE_FORMAT) : "Not yet processed");
        detailTable.addCell(rightCol);

        document.add(detailTable);
    }

    private void addReservationDetailsCard(Document document, Payment payment) {
        if (payment.getReservation() == null) return;

        document.add(new Paragraph("Reservation Details")
                .setFontSize(14)
                .setBold()
                .setFontColor(SECONDARY_COLOR)
                .setMarginBottom(10));

        Table detailTable = new Table(UnitValue.createPercentArray(new float[]{50, 50}))
                .useAllAvailableWidth()
                .setBorder(new SolidBorder(BORDER_COLOR, 1))
                .setMarginBottom(20);

        Cell leftCol = new Cell().setBorder(Border.NO_BORDER).setPadding(16);
        addDetailRow(leftCol, "Booking ID", payment.getReservation().getReservationCode());
        addDetailRow(leftCol, "Status", payment.getReservation().getStatus().getDisplayName());
        addDetailRow(leftCol, "Slot", payment.getReservation().getSlotNumber() != null ? payment.getReservation().getSlotNumber() : "N/A");
        addDetailRow(leftCol, "Location", payment.getReservation().getSlotLocation() != null ? payment.getReservation().getSlotLocation() : "N/A");
        detailTable.addCell(leftCol);

        Cell rightCol = new Cell().setBorder(Border.NO_BORDER).setPadding(16);
        addDetailRow(rightCol, "Start Time", payment.getReservation().getStartTime() != null ? payment.getReservation().getStartTime().format(DATE_FORMAT) : "N/A");
        addDetailRow(rightCol, "End Time", payment.getReservation().getEndTime() != null ? payment.getReservation().getEndTime().format(DATE_FORMAT) : "N/A");
        addDetailRow(rightCol, "Hourly Rate", "LKR " + (payment.getReservation().getHourlyRate() != null ? payment.getReservation().getHourlyRate().toString() : "0.00"));
        addDetailRow(rightCol, "VIP Section", payment.getReservation().isVipSection() ? "Yes" : "No");
        detailTable.addCell(rightCol);

        document.add(detailTable);
    }

    private void addAmountBreakdown(Document document, Payment payment) {
        document.add(new Paragraph("Amount Breakdown")
                .setFontSize(14)
                .setBold()
                .setFontColor(SECONDARY_COLOR)
                .setMarginBottom(10));

        Table amountTable = new Table(UnitValue.createPercentArray(new float[]{60, 40}))
                .useAllAvailableWidth()
                .setBorder(new SolidBorder(BORDER_COLOR, 1))
                .setMarginBottom(20);

        // Total Amount row
        addAmountRow(amountTable, "Total Amount", "LKR " + formatAmount(payment.getTotalAmount()), DARK_TEXT, false);

        // Discount row (if applicable)
        if (payment.getDiscountAmount() != null && payment.getDiscountAmount().compareTo(BigDecimal.ZERO) > 0) {
            addAmountRow(amountTable, "Discount (" + (payment.getDiscountCodeUsed() != null ? payment.getDiscountCodeUsed() : "Applied") + ")",
                    "- LKR " + formatAmount(payment.getDiscountAmount()), DANGER_COLOR, false);
        }

        // Loyalty points discount row (if applicable)
        if (payment.getLoyaltyPointsDiscount() != null && payment.getLoyaltyPointsDiscount().compareTo(BigDecimal.ZERO) > 0) {
            addAmountRow(amountTable, "Loyalty Points (" + payment.getLoyaltyPointsUsed() + " pts)",
                    "- LKR " + formatAmount(payment.getLoyaltyPointsDiscount()), PURPLE_COLOR, false);
        }

        // Divider row
        Cell dividerLeft = new Cell().setBorder(Border.NO_BORDER).setBackgroundColor(LIGHT_BG).setHeight(2);
        dividerLeft.add(new Paragraph("").setFontSize(1));
        amountTable.addCell(dividerLeft);
        Cell dividerRight = new Cell().setBorder(Border.NO_BORDER).setBackgroundColor(LIGHT_BG).setHeight(2);
        dividerRight.add(new Paragraph("").setFontSize(1));
        amountTable.addCell(dividerRight);

        // Final Amount row
        addAmountRow(amountTable, "Final Amount (Paid)", "LKR " + formatAmount(payment.getFinalAmount()), SUCCESS_COLOR, true);

        document.add(amountTable);
    }

    private void addAmountRow(Table table, String label, String value, DeviceRgb valueColor, boolean bold) {
        Cell labelCell = new Cell()
                .setBorder(new SolidBorder(BORDER_COLOR, 0.5f))
                .setPadding(10)
                .setBackgroundColor(WHITE);
        Paragraph labelPara = new Paragraph(label).setFontSize(11).setFontColor(SECONDARY_COLOR);
        if (bold) labelPara.setBold();
        labelCell.add(labelPara);
        table.addCell(labelCell);

        Cell valueCell = new Cell()
                .setBorder(new SolidBorder(BORDER_COLOR, 0.5f))
                .setPadding(10)
                .setBackgroundColor(WHITE)
                .setTextAlignment(TextAlignment.RIGHT);
        Paragraph valuePara = new Paragraph(value).setFontSize(bold ? 14 : 11).setFontColor(valueColor);
        if (bold) valuePara.setBold();
        valueCell.add(valuePara);
        table.addCell(valueCell);
    }

    // ==================== MULTI-PAYMENT REPORT COMPONENTS ====================

    private void addPaymentSummaryStats(Document document, List<Payment> payments,
                                         LocalDateTime startDate, LocalDateTime endDate) {
        document.add(new Paragraph("Summary Overview")
                .setFontSize(14)
                .setBold()
                .setFontColor(SECONDARY_COLOR)
                .setMarginBottom(10));

        long totalTransactions = payments.size();
        long completedCount = payments.stream().filter(p -> p.getPaymentStatus() == Payment.PaymentStatus.COMPLETED).count();
        long pendingCount = payments.stream().filter(p -> p.isPending()).count();
        long failedCount = payments.stream().filter(p -> p.getPaymentStatus() == Payment.PaymentStatus.FAILED).count();

        BigDecimal totalRevenue = payments.stream()
                .filter(p -> p.getPaymentStatus() == Payment.PaymentStatus.COMPLETED)
                .map(Payment::getFinalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalDiscounts = payments.stream()
                .filter(p -> p.getPaymentStatus() == Payment.PaymentStatus.COMPLETED 
                        && p.getDiscountAmount() != null 
                        && p.getDiscountAmount().compareTo(BigDecimal.ZERO) > 0)
                .map(Payment::getDiscountAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Loyalty payment statistics
        long loyaltyPaymentCount = payments.stream()
                .filter(p -> p.getLoyaltyPointsUsed() != null && p.getLoyaltyPointsUsed() > 0)
                .count();

        BigDecimal totalLoyaltyDiscount = payments.stream()
                .filter(p -> p.getLoyaltyPointsDiscount() != null 
                        && p.getLoyaltyPointsDiscount().compareTo(BigDecimal.ZERO) > 0)
                .map(Payment::getLoyaltyPointsDiscount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Actual revenue (excluding loyalty-only payments)
        BigDecimal actualRevenue = payments.stream()
                .filter(p -> p.getPaymentStatus() == Payment.PaymentStatus.COMPLETED 
                        && p.getPaymentMethod() != Payment.PaymentMethod.LOYALTY_POINTS)
                .map(Payment::getFinalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Summary cards
        Table summaryTable = new Table(UnitValue.createPercentArray(new float[]{20, 20, 20, 20, 20}))
                .useAllAvailableWidth()
                .setMarginBottom(20);

        summaryTable.addCell(createStatCard("Total Transactions", String.valueOf(totalTransactions), PRIMARY_COLOR));
        summaryTable.addCell(createStatCard("Completed", String.valueOf(completedCount), SUCCESS_COLOR));
        summaryTable.addCell(createStatCard("Pending", String.valueOf(pendingCount), WARNING_COLOR));
        summaryTable.addCell(createStatCard("Failed", String.valueOf(failedCount), DANGER_COLOR));
        summaryTable.addCell(createStatCard("Total Revenue", "LKR " + formatAmount(totalRevenue), new DeviceRgb(111, 66, 193)));

        document.add(summaryTable);

        // Loyalty & Actual Revenue breakdown
        if (loyaltyPaymentCount > 0 || totalLoyaltyDiscount.compareTo(BigDecimal.ZERO) > 0) {
            Table loyaltyTable = new Table(UnitValue.createPercentArray(new float[]{25, 25, 25, 25}))
                    .useAllAvailableWidth()
                    .setMarginBottom(20);
            loyaltyTable.addCell(createStatCard("Actual Cash Income", "LKR " + formatAmount(actualRevenue), SUCCESS_COLOR));
            loyaltyTable.addCell(createStatCard("Loyalty Discounts", "LKR " + formatAmount(totalLoyaltyDiscount), PURPLE_COLOR));
            loyaltyTable.addCell(createStatCard("Loyalty Payments", String.valueOf(loyaltyPaymentCount), PURPLE_COLOR));
            loyaltyTable.addCell(createStatCard("* Loyalty = Not Income", "See note below", MUTED_TEXT));
            document.add(loyaltyTable);

            document.add(new Paragraph("* Note: Loyalty point payments are not actual cash income. " +
                    "\"Actual Cash Income\" reflects only real monetary transactions.")
                    .setFontSize(8)
                    .setItalic()
                    .setFontColor(MUTED_TEXT)
                    .setMarginBottom(15));
        }

        // Additional stats row
        if (totalDiscounts.compareTo(BigDecimal.ZERO) > 0) {
            Table discountTable = new Table(UnitValue.createPercentArray(new float[]{50, 50}))
                    .useAllAvailableWidth()
                    .setMarginBottom(20);
            long discountUsages = payments.stream()
                    .filter(p -> p.getDiscountAmount() != null && p.getDiscountAmount().compareTo(BigDecimal.ZERO) > 0)
                    .count();
            discountTable.addCell(createStatCard("Discount Usages", String.valueOf(discountUsages), INFO_COLOR));
            discountTable.addCell(createStatCard("Total Discounts Given", "LKR " + formatAmount(totalDiscounts), DANGER_COLOR));
            document.add(discountTable);
        }
    }

    private void addPaymentStatusBreakdown(Document document, List<Payment> payments) {
        if (payments.isEmpty()) return;

        document.add(new Paragraph("Payment Method Breakdown")
                .setFontSize(14)
                .setBold()
                .setFontColor(SECONDARY_COLOR)
                .setMarginBottom(10));

        // Count payment methods
        java.util.Map<Payment.PaymentMethod, Long> methodCounts = payments.stream()
                .filter(p -> p.getPaymentMethod() != null)
                .collect(java.util.stream.Collectors.groupingBy(Payment::getPaymentMethod, java.util.stream.Collectors.counting()));

        if (!methodCounts.isEmpty()) {
            int cols = Math.min(methodCounts.size(), 5);
            float[] widths = new float[cols];
            java.util.Arrays.fill(widths, 100f / cols);
            Table methodTable = new Table(UnitValue.createPercentArray(widths))
                    .useAllAvailableWidth()
                    .setMarginBottom(20);

            DeviceRgb[] colors = {PRIMARY_COLOR, SUCCESS_COLOR, WARNING_COLOR, INFO_COLOR, PURPLE_COLOR};
            int idx = 0;
            for (java.util.Map.Entry<Payment.PaymentMethod, Long> entry : methodCounts.entrySet()) {
                methodTable.addCell(createStatCard(
                        entry.getKey().getDisplayName(),
                        String.valueOf(entry.getValue()),
                        colors[idx % colors.length]));
                idx++;
            }
            document.add(methodTable);
        }
    }

    private void addPaymentsTable(Document document, List<Payment> payments) {
        document.add(new Paragraph("Payment Transactions (" + payments.size() + " records)")
                .setFontSize(14)
                .setBold()
                .setFontColor(SECONDARY_COLOR)
                .setMarginBottom(10));

        if (payments.isEmpty()) {
            document.add(new Paragraph("No payment transactions found for the selected period.")
                    .setFontSize(11)
                    .setFontColor(MUTED_TEXT)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginTop(20)
                    .setMarginBottom(20));
            return;
        }

        // Table with columns
        Table table = new Table(UnitValue.createPercentArray(new float[]{4, 11, 12, 11, 9, 9, 9, 9, 8, 9, 9}))
                .useAllAvailableWidth()
                .setMarginBottom(20);

        // Header row
        String[] headers = {"#", "Payment Code", "Booking ID", "Customer", "Method", "Total", "Discount", "Final", "Status", "Loyalty", "Date"};
        for (String header : headers) {
            Cell headerCell = new Cell()
                    .setBackgroundColor(PRIMARY_COLOR)
                    .setPadding(7)
                    .setBorder(Border.NO_BORDER);
            headerCell.add(new Paragraph(header)
                    .setFontSize(8)
                    .setBold()
                    .setFontColor(WHITE)
                    .setTextAlignment(TextAlignment.CENTER));
            table.addHeaderCell(headerCell);
        }

        // Data rows - limit to 200 for PDF performance
        int displayLimit = Math.min(payments.size(), 200);
        boolean alternate = false;
        for (int i = 0; i < displayLimit; i++) {
            Payment p = payments.get(i);
            DeviceRgb rowBg = alternate ? LIGHT_BG : WHITE;
            alternate = !alternate;

            // #
            table.addCell(createDataCell(String.valueOf(i + 1), rowBg, TextAlignment.CENTER));

            // Payment Code
            String payCode = p.getPaymentCode() != null ? p.getPaymentCode() : "N/A";
            if (payCode.length() > 15) payCode = payCode.substring(0, 15) + "...";
            table.addCell(createDataCell(payCode, rowBg, TextAlignment.LEFT));

            // Booking ID
            String bookingId = "N/A";
            try {
                if (p.getReservation() != null && p.getReservation().getReservationCode() != null) {
                    bookingId = p.getReservation().getReservationCode();
                }
            } catch (Exception e) {
                bookingId = "N/A";
            }
            table.addCell(createDataCell(bookingId, rowBg, TextAlignment.LEFT));

            // Customer
            String customer = "N/A";
            try {
                if (p.getUser() != null && p.getUser().getFullName() != null) {
                    customer = p.getUser().getFullName();
                    if (customer.length() > 15) customer = customer.substring(0, 15) + "...";
                }
            } catch (Exception e) {
                customer = "N/A";
            }
            table.addCell(createDataCell(customer, rowBg, TextAlignment.LEFT));

            // Payment Method
            String method = p.getPaymentMethod() != null ? p.getPaymentMethod().getDisplayName() : "N/A";
            table.addCell(createDataCell(method, rowBg, TextAlignment.CENTER));

            // Total Amount
            table.addCell(createDataCell("LKR " + formatAmount(p.getTotalAmount()), rowBg, TextAlignment.RIGHT));

            // Discount
            String discountStr = "LKR 0.00";
            if (p.getDiscountAmount() != null && p.getDiscountAmount().compareTo(BigDecimal.ZERO) > 0) {
                discountStr = "LKR " + formatAmount(p.getDiscountAmount());
            }
            table.addCell(createDataCell(discountStr, rowBg, TextAlignment.RIGHT));

            // Final Amount
            table.addCell(createDataCell("LKR " + formatAmount(p.getFinalAmount()), rowBg, TextAlignment.RIGHT));

            // Status with color
            Cell statusCell = new Cell()
                    .setBackgroundColor(rowBg)
                    .setPadding(6)
                    .setBorder(new SolidBorder(BORDER_COLOR, 0.5f))
                    .setTextAlignment(TextAlignment.CENTER);
            DeviceRgb statusColor = getPaymentStatusColor(p.getPaymentStatus());
            statusCell.add(new Paragraph(p.getPaymentStatus().getDisplayName())
                    .setFontSize(7)
                    .setBold()
                    .setFontColor(statusColor));
            table.addCell(statusCell);

            // Loyalty indicator
            Cell loyaltyCell = new Cell()
                    .setBackgroundColor(rowBg)
                    .setPadding(6)
                    .setBorder(new SolidBorder(BORDER_COLOR, 0.5f))
                    .setTextAlignment(TextAlignment.CENTER);
            if (p.getLoyaltyPointsUsed() != null && p.getLoyaltyPointsUsed() > 0) {
                String loyaltyText = p.getLoyaltyPointsUsed() + " pts";
                if (p.getPaymentMethod() == Payment.PaymentMethod.LOYALTY_POINTS) {
                    loyaltyText = "FULL (" + p.getLoyaltyPointsUsed() + " pts)";
                }
                loyaltyCell.add(new Paragraph(loyaltyText)
                        .setFontSize(7)
                        .setBold()
                        .setFontColor(PURPLE_COLOR));
            } else {
                loyaltyCell.add(new Paragraph("-")
                        .setFontSize(7)
                        .setFontColor(MUTED_TEXT));
            }
            table.addCell(loyaltyCell);

            // Date
            String dateStr = p.getCreatedAt() != null ? p.getCreatedAt().format(DATE_ONLY_FORMAT) : "N/A";
            table.addCell(createDataCell(dateStr, rowBg, TextAlignment.CENTER));
        }

        document.add(table);

        if (payments.size() > displayLimit) {
            document.add(new Paragraph("... and " + (payments.size() - displayLimit) + " more transactions (showing first " + displayLimit + ")")
                    .setFontSize(9)
                    .setFontColor(MUTED_TEXT)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginBottom(15));
        }

        // Grand total row
        addGrandTotal(document, payments);
    }

    private void addGrandTotal(Document document, List<Payment> payments) {
        BigDecimal grandTotal = payments.stream()
                .filter(p -> p.getPaymentStatus() == Payment.PaymentStatus.COMPLETED)
                .map(Payment::getFinalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalPending = payments.stream()
                .filter(p -> p.isPending())
                .map(Payment::getFinalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Table totalTable = new Table(UnitValue.createPercentArray(new float[]{50, 50}))
                .useAllAvailableWidth()
                .setMarginBottom(10);

        // Completed revenue
        Cell completedCell = new Cell()
                .setBorder(new SolidBorder(SUCCESS_COLOR, 2))
                .setPadding(12)
                .setBackgroundColor(WHITE);
        completedCell.add(new Paragraph("Total Completed Revenue")
                .setFontSize(10)
                .setFontColor(MUTED_TEXT)
                .setMarginBottom(4));
        completedCell.add(new Paragraph("LKR " + formatAmount(grandTotal))
                .setFontSize(18)
                .setBold()
                .setFontColor(SUCCESS_COLOR));
        totalTable.addCell(completedCell);

        // Pending amount
        Cell pendingCell = new Cell()
                .setBorder(new SolidBorder(WARNING_COLOR, 2))
                .setPadding(12)
                .setBackgroundColor(WHITE);
        pendingCell.add(new Paragraph("Total Pending Amount")
                .setFontSize(10)
                .setFontColor(MUTED_TEXT)
                .setMarginBottom(4));
        pendingCell.add(new Paragraph("LKR " + formatAmount(totalPending))
                .setFontSize(18)
                .setBold()
                .setFontColor(WARNING_COLOR));
        totalTable.addCell(pendingCell);

        document.add(totalTable);
    }

    // ==================== HELPER METHODS ====================

    private Cell createStatCard(String label, String value, DeviceRgb accentColor) {
        Cell cell = new Cell()
                .setBorder(new SolidBorder(BORDER_COLOR, 1))
                .setPadding(10)
                .setBackgroundColor(WHITE);

        // Accent top line
        Div accent = new Div()
                .setBackgroundColor(accentColor)
                .setHeight(3)
                .setWidth(UnitValue.createPercentValue(40))
                .setMarginBottom(6);
        cell.add(accent);

        cell.add(new Paragraph(value)
                .setFontSize(16)
                .setBold()
                .setFontColor(DARK_TEXT)
                .setMarginBottom(2));
        cell.add(new Paragraph(label)
                .setFontSize(8)
                .setFontColor(MUTED_TEXT));

        return cell;
    }

    private Cell createDataCell(String text, DeviceRgb bgColor, TextAlignment alignment) {
        Cell cell = new Cell()
                .setBackgroundColor(bgColor)
                .setPadding(6)
                .setBorder(new SolidBorder(BORDER_COLOR, 0.5f))
                .setTextAlignment(alignment);
        cell.add(new Paragraph(text != null ? text : "N/A")
                .setFontSize(8)
                .setFontColor(DARK_TEXT));
        return cell;
    }

    private void addDetailRow(Cell cell, String label, String value) {
        cell.add(new Paragraph(label)
                .setFontSize(8)
                .setFontColor(MUTED_TEXT)
                .setMarginBottom(1));
        cell.add(new Paragraph(value != null ? value : "N/A")
                .setFontSize(10)
                .setBold()
                .setFontColor(DARK_TEXT)
                .setMarginBottom(10));
    }

    private DeviceRgb getPaymentStatusColor(Payment.PaymentStatus status) {
        if (status == null) return MUTED_TEXT;
        switch (status) {
            case COMPLETED: return SUCCESS_COLOR;
            case PENDING:
            case PROCESSING: return WARNING_COLOR;
            case FAILED: return DANGER_COLOR;
            case CANCELLED: return MUTED_TEXT;
            case REFUNDED: return INFO_COLOR;
            default: return MUTED_TEXT;
        }
    }

    private String formatAmount(BigDecimal amount) {
        if (amount == null) return "0.00";
        return String.format("%,.2f", amount);
    }
}
