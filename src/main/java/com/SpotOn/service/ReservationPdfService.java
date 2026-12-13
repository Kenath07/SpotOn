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
import com.SpotOn.model.Reservation;
import com.SpotOn.model.Reservation.ReservationStatus;
import com.SpotOn.repository.ReservationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ReservationPdfService {

    @Autowired
    private ReservationRepository reservationRepository;

    // Brand colors (matching PaymentPdfService / ParkingLotPdfService)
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

    // ==================== SINGLE RESERVATION PDF ====================

    /**
     * Generate a detailed PDF for a single reservation booking
     */
    public byte[] generateSingleReservationPdf(Long reservationId) {
        try {
            Reservation reservation = reservationRepository.findById(reservationId)
                    .orElseThrow(() -> new RuntimeException("Reservation not found"));

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            PdfWriter writer = new PdfWriter(baos);
            PdfDocument pdfDoc = new PdfDocument(writer);
            Document document = new Document(pdfDoc, PageSize.A4);
            document.setMargins(40, 40, 40, 40);

            // Header
            addReportHeader(document, "Reservation Details", "Booking #" + reservation.getReservationCode());

            // Status banner
            addStatusBanner(document, reservation);

            // Reservation info card
            addReservationInfoCard(document, reservation);

            // Parking details card
            addParkingDetailsCard(document, reservation);

            // Cost breakdown
            addCostBreakdown(document, reservation);

            // Footer
            addReportFooter(document);

            document.close();
            return baos.toByteArray();

        } catch (Exception e) {
            throw new RuntimeException("Failed to generate Reservation PDF: " + e.getMessage(), e);
        }
    }

    // ==================== MULTI-RESERVATION REPORT PDFs ====================

    /**
     * Generate PDF for today's reservations
     */
    public byte[] generateDailyReservationsPdf() {
        List<Reservation> reservations = reservationRepository.findTodaysReservations(LocalDateTime.now());
        LocalDateTime now = LocalDateTime.now();
        String dateStr = now.format(DATE_ONLY_FORMAT);
        return generateReservationListPdf(reservations,
                "Daily Reservation Report",
                "All reservations for " + dateStr,
                now.toLocalDate().atStartOfDay(), now);
    }

    /**
     * Generate PDF for this week's reservations
     */
    public byte[] generateWeeklyReservationsPdf() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startOfWeek = now.toLocalDate().with(DayOfWeek.MONDAY).atStartOfDay();
        List<Reservation> reservations = reservationRepository.findReservationsByDateRange(startOfWeek, now);
        return generateReservationListPdf(reservations,
                "Weekly Reservation Report",
                "Reservations from " + startOfWeek.format(DATE_ONLY_FORMAT) + " to " + now.format(DATE_ONLY_FORMAT),
                startOfWeek, now);
    }

    /**
     * Generate PDF for this month's reservations
     */
    public byte[] generateMonthlyReservationsPdf() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startOfMonth = now.toLocalDate().withDayOfMonth(1).atStartOfDay();
        List<Reservation> reservations = reservationRepository.findReservationsByDateRange(startOfMonth, now);
        return generateReservationListPdf(reservations,
                "Monthly Reservation Report",
                "Reservations for " + now.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                startOfMonth, now);
    }

    /**
     * Generate PDF for a custom date range
     */
    public byte[] generateCustomDateRangeReservationsPdf(LocalDateTime startDate, LocalDateTime endDate) {
        List<Reservation> reservations = reservationRepository.findReservationsByDateRange(startDate, endDate);
        return generateReservationListPdf(reservations,
                "Custom Period Reservation Report",
                "Reservations from " + startDate.format(DATE_ONLY_FORMAT) + " to " + endDate.format(DATE_ONLY_FORMAT),
                startDate, endDate);
    }

    /**
     * Generate PDF for all reservations
     */
    public byte[] generateAllReservationsPdf() {
        List<Reservation> reservations = reservationRepository.findAll();
        return generateReservationListPdf(reservations,
                "Complete Reservation History Report",
                "All reservations in the SpotOn system",
                null, null);
    }

    /**
     * Generate PDF report for a specific user's reservations (client-side)
     */
    public byte[] generateUserReservationsPdf(Long userId) {
        List<Reservation> reservations = reservationRepository.findByUserIdOrderByCreatedAtDesc(userId);
        String userName = reservations.isEmpty() ? "User" :
                (reservations.get(0).getUser() != null ? reservations.get(0).getUser().getFullName() : "User");
        return generateReservationListPdf(reservations,
                "My Reservations Report",
                "All reservations for " + userName,
                null, null);
    }

    /**
     * Generate PDF report for a filtered set of reservations
     */
    public byte[] generateFilteredReservationsPdf(List<Long> reservationIds, Long userId) {
        // Fetch all requested reservations
        List<Reservation> allSelected = reservationRepository.findAllById(reservationIds);
        
        // Filter to ensure they belong to this user and sort by date
        List<Reservation> filtered = allSelected.stream()
                .filter(r -> r.getUser() != null && r.getUser().getId().equals(userId))
                .sorted((r1, r2) -> r2.getStartTime().compareTo(r1.getStartTime()))
                .collect(Collectors.toList());
        
        return generateReservationListPdf(filtered,
                "Filtered Reservations Report",
                "Selected reservations from your current view",
                null, null);
    }

    // ==================== CORE REPORT GENERATOR ====================

    private byte[] generateReservationListPdf(List<Reservation> reservations, String title, String subtitle,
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
            addReservationSummaryStats(document, reservations, startDate, endDate);

            // Status breakdown
            addStatusBreakdown(document, reservations);

            // Reservations table
            addReservationsTable(document, reservations);

            // Footer
            addReportFooter(document);

            document.close();
            return baos.toByteArray();

        } catch (Exception e) {
            throw new RuntimeException("Failed to generate Reservation Report PDF: " + e.getMessage(), e);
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
        brandCell.add(new Paragraph("Reservation Management System")
                .setFontSize(10)
                .setFontColor(MUTED_TEXT));
        headerTable.addCell(brandCell);

        // Right side - Report info
        Cell infoCell = new Cell().setBorder(Border.NO_BORDER)
                .setTextAlignment(TextAlignment.RIGHT);
        infoCell.add(new Paragraph("RESERVATION REPORT")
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
        leftFooter.add(new Paragraph("SpotOn - Reservation Management System")
                .setFontSize(8)
                .setFontColor(MUTED_TEXT));
        leftFooter.add(new Paragraph("This is an auto-generated reservation report. For official records only.")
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

    // ==================== SINGLE RESERVATION COMPONENTS ====================

    private void addStatusBanner(Document document, Reservation reservation) {
        DeviceRgb statusColor = getReservationStatusColor(reservation.getStatus());
        String statusText = reservation.getStatus().getDisplayName();

        Table bannerTable = new Table(UnitValue.createPercentArray(new float[]{100}))
                .useAllAvailableWidth()
                .setMarginBottom(20);

        Cell bannerCell = new Cell()
                .setBackgroundColor(statusColor)
                .setPadding(12)
                .setBorder(Border.NO_BORDER)
                .setTextAlignment(TextAlignment.CENTER);
        bannerCell.add(new Paragraph("Reservation Status: " + statusText.toUpperCase())
                .setFontSize(14)
                .setBold()
                .setFontColor(WHITE));
        bannerTable.addCell(bannerCell);

        document.add(bannerTable);
    }

    private void addReservationInfoCard(Document document, Reservation reservation) {
        document.add(new Paragraph("Reservation Information")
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
        addDetailRow(leftCol, "Reservation Code", reservation.getReservationCode());
        addDetailRow(leftCol, "Status", reservation.getStatus().getDisplayName());
        addDetailRow(leftCol, "Customer",
                reservation.getUser() != null ? reservation.getUser().getFullName() : "N/A");
        addDetailRow(leftCol, "Email",
                reservation.getUser() != null ? reservation.getUser().getEmail() : "N/A");
        detailTable.addCell(leftCol);

        // Right column
        Cell rightCol = new Cell().setBorder(Border.NO_BORDER).setPadding(16);
        addDetailRow(rightCol, "Vehicle",
                reservation.getVehicle() != null
                        ? reservation.getVehicle().getBrand() + " " + reservation.getVehicle().getModel()
                        : "N/A");
        addDetailRow(rightCol, "License Plate",
                reservation.getVehicleLicensePlate() != null ? reservation.getVehicleLicensePlate() : "N/A");
        addDetailRow(rightCol, "Created",
                reservation.getCreatedAt() != null ? reservation.getCreatedAt().format(DATE_FORMAT) : "N/A");
        addDetailRow(rightCol, "Created By",
                reservation.isCreatedByAdmin() ? "Admin" : "Client");
        detailTable.addCell(rightCol);

        document.add(detailTable);
    }

    private void addParkingDetailsCard(Document document, Reservation reservation) {
        document.add(new Paragraph("Parking Details")
                .setFontSize(14)
                .setBold()
                .setFontColor(SECONDARY_COLOR)
                .setMarginBottom(10));

        Table detailTable = new Table(UnitValue.createPercentArray(new float[]{50, 50}))
                .useAllAvailableWidth()
                .setBorder(new SolidBorder(BORDER_COLOR, 1))
                .setMarginBottom(20);

        Cell leftCol = new Cell().setBorder(Border.NO_BORDER).setPadding(16);
        addDetailRow(leftCol, "Slot Number",
                reservation.getSlotNumber() != null ? reservation.getSlotNumber() : "N/A");
        addDetailRow(leftCol, "Location",
                reservation.getSlotLocation() != null ? reservation.getSlotLocation() : "N/A");
        addDetailRow(leftCol, "VIP Section", reservation.isVipSection() ? "Yes" : "No");
        addDetailRow(leftCol, "Hourly Rate",
                "LKR " + (reservation.getHourlyRate() != null ? formatAmount(reservation.getHourlyRate()) : "0.00"));
        detailTable.addCell(leftCol);

        Cell rightCol = new Cell().setBorder(Border.NO_BORDER).setPadding(16);
        addDetailRow(rightCol, "Scheduled Start",
                reservation.getStartTime() != null ? reservation.getStartTime().format(DATE_FORMAT) : "N/A");
        addDetailRow(rightCol, "Scheduled End",
                reservation.getEndTime() != null ? reservation.getEndTime().format(DATE_FORMAT) : "N/A");
        addDetailRow(rightCol, "Actual Start",
                reservation.getActualStartTime() != null ? reservation.getActualStartTime().format(DATE_FORMAT) : "Not started");
        addDetailRow(rightCol, "Actual End",
                reservation.getActualEndTime() != null ? reservation.getActualEndTime().format(DATE_FORMAT) : "Not ended");
        detailTable.addCell(rightCol);

        document.add(detailTable);
    }

    private void addCostBreakdown(Document document, Reservation reservation) {
        document.add(new Paragraph("Cost Breakdown")
                .setFontSize(14)
                .setBold()
                .setFontColor(SECONDARY_COLOR)
                .setMarginBottom(10));

        Table amountTable = new Table(UnitValue.createPercentArray(new float[]{60, 40}))
                .useAllAvailableWidth()
                .setBorder(new SolidBorder(BORDER_COLOR, 1))
                .setMarginBottom(20);

        // Hourly Rate
        addAmountRow(amountTable, "Hourly Rate",
                "LKR " + formatAmount(reservation.getHourlyRate()), DARK_TEXT, false);

        // Duration
        if (reservation.getStartTime() != null && reservation.getEndTime() != null) {
            long minutes = java.time.Duration.between(reservation.getStartTime(), reservation.getEndTime()).toMinutes();
            double hours = Math.max(1.0, Math.ceil(minutes / 60.0));
            addAmountRow(amountTable, "Scheduled Duration", String.format("%.0f hour(s)", hours), DARK_TEXT, false);
        }

        // Estimated Cost
        addAmountRow(amountTable, "Estimated Cost",
                "LKR " + formatAmount(reservation.getEstimatedCost()), INFO_COLOR, false);

        // Divider row
        Cell dividerLeft = new Cell().setBorder(Border.NO_BORDER).setBackgroundColor(LIGHT_BG).setHeight(2);
        dividerLeft.add(new Paragraph("").setFontSize(1));
        amountTable.addCell(dividerLeft);
        Cell dividerRight = new Cell().setBorder(Border.NO_BORDER).setBackgroundColor(LIGHT_BG).setHeight(2);
        dividerRight.add(new Paragraph("").setFontSize(1));
        amountTable.addCell(dividerRight);

        // Final Cost
        if (reservation.getFinalCost() != null && reservation.getFinalCost().compareTo(BigDecimal.ZERO) > 0) {
            addAmountRow(amountTable, "Final Cost", "LKR " + formatAmount(reservation.getFinalCost()), SUCCESS_COLOR, true);
        } else {
            addAmountRow(amountTable, "Final Cost", "Pending", WARNING_COLOR, true);
        }

        document.add(amountTable);

        // Notes section
        if (reservation.getNotes() != null && !reservation.getNotes().isBlank()) {
            document.add(new Paragraph("Notes")
                    .setFontSize(12)
                    .setBold()
                    .setFontColor(SECONDARY_COLOR)
                    .setMarginBottom(5));

            Table notesTable = new Table(UnitValue.createPercentArray(new float[]{100}))
                    .useAllAvailableWidth()
                    .setMarginBottom(20);
            Cell notesCell = new Cell()
                    .setBackgroundColor(LIGHT_BG)
                    .setPadding(12)
                    .setBorder(new SolidBorder(BORDER_COLOR, 1));
            notesCell.add(new Paragraph(reservation.getNotes())
                    .setFontSize(10)
                    .setFontColor(SECONDARY_COLOR));
            notesTable.addCell(notesCell);
            document.add(notesTable);
        }
    }

    // ==================== MULTI-RESERVATION REPORT COMPONENTS ====================

    private void addReservationSummaryStats(Document document, List<Reservation> reservations,
                                             LocalDateTime startDate, LocalDateTime endDate) {
        document.add(new Paragraph("Summary Overview")
                .setFontSize(14)
                .setBold()
                .setFontColor(SECONDARY_COLOR)
                .setMarginBottom(10));

        long totalReservations = reservations.size();
        long confirmedCount = reservations.stream()
                .filter(r -> r.getStatus() == ReservationStatus.CONFIRMED).count();
        long inProgressCount = reservations.stream()
                .filter(r -> r.getStatus() == ReservationStatus.IN_PROGRESS).count();
        long completedCount = reservations.stream()
                .filter(r -> r.getStatus() == ReservationStatus.COMPLETED).count();
        long cancelledCount = reservations.stream()
                .filter(r -> r.getStatus() == ReservationStatus.CANCELLED).count();

        BigDecimal totalEstimatedRevenue = reservations.stream()
                .filter(r -> r.getEstimatedCost() != null)
                .map(Reservation::getEstimatedCost)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalActualRevenue = reservations.stream()
                .filter(r -> r.getStatus() == ReservationStatus.COMPLETED && r.getFinalCost() != null)
                .map(Reservation::getFinalCost)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Summary cards - first row
        Table summaryTable = new Table(UnitValue.createPercentArray(new float[]{20, 20, 20, 20, 20}))
                .useAllAvailableWidth()
                .setMarginBottom(10);

        summaryTable.addCell(createStatCard("Total Reservations", String.valueOf(totalReservations), PRIMARY_COLOR));
        summaryTable.addCell(createStatCard("Confirmed", String.valueOf(confirmedCount), INFO_COLOR));
        summaryTable.addCell(createStatCard("In Progress", String.valueOf(inProgressCount), WARNING_COLOR));
        summaryTable.addCell(createStatCard("Completed", String.valueOf(completedCount), SUCCESS_COLOR));
        summaryTable.addCell(createStatCard("Cancelled", String.valueOf(cancelledCount), DANGER_COLOR));

        document.add(summaryTable);

        // Revenue cards - second row
        long pendingCount = reservations.stream()
                .filter(r -> r.getStatus() == ReservationStatus.PENDING).count();
        long noShowCount = reservations.stream()
                .filter(r -> r.getStatus() == ReservationStatus.NO_SHOW).count();
        long vipCount = reservations.stream()
                .filter(Reservation::isVipSection).count();
        long adminCreatedCount = reservations.stream()
                .filter(Reservation::isCreatedByAdmin).count();

        Table revenueTable = new Table(UnitValue.createPercentArray(new float[]{25, 25, 25, 25}))
                .useAllAvailableWidth()
                .setMarginBottom(20);

        revenueTable.addCell(createStatCard("Estimated Revenue", "LKR " + formatAmount(totalEstimatedRevenue), PURPLE_COLOR));
        revenueTable.addCell(createStatCard("Actual Revenue", "LKR " + formatAmount(totalActualRevenue), SUCCESS_COLOR));
        revenueTable.addCell(createStatCard("VIP Reservations", String.valueOf(vipCount), new DeviceRgb(255, 152, 0)));
        revenueTable.addCell(createStatCard("Admin Created", String.valueOf(adminCreatedCount), SECONDARY_COLOR));

        document.add(revenueTable);

        // Additional info
        if (pendingCount > 0 || noShowCount > 0) {
            Table extraTable = new Table(UnitValue.createPercentArray(new float[]{50, 50}))
                    .useAllAvailableWidth()
                    .setMarginBottom(20);
            extraTable.addCell(createStatCard("Pending Confirmation", String.valueOf(pendingCount), WARNING_COLOR));
            extraTable.addCell(createStatCard("No Shows", String.valueOf(noShowCount), DANGER_COLOR));
            document.add(extraTable);
        }
    }

    private void addStatusBreakdown(Document document, List<Reservation> reservations) {
        if (reservations.isEmpty()) return;

        document.add(new Paragraph("Location Breakdown")
                .setFontSize(14)
                .setBold()
                .setFontColor(SECONDARY_COLOR)
                .setMarginBottom(10));

        // Count reservations per location
        Map<String, Long> locationCounts = reservations.stream()
                .filter(r -> r.getSlotLocation() != null)
                .collect(Collectors.groupingBy(
                        r -> r.getSlotLocation() != null ? r.getSlotLocation() : "Unknown",
                        Collectors.counting()));

        if (!locationCounts.isEmpty()) {
            int cols = Math.min(locationCounts.size(), 5);
            float[] widths = new float[cols];
            java.util.Arrays.fill(widths, 100f / cols);
            Table locationTable = new Table(UnitValue.createPercentArray(widths))
                    .useAllAvailableWidth()
                    .setMarginBottom(20);

            DeviceRgb[] colors = {PRIMARY_COLOR, SUCCESS_COLOR, WARNING_COLOR, INFO_COLOR, PURPLE_COLOR};
            int idx = 0;
            for (Map.Entry<String, Long> entry : locationCounts.entrySet()) {
                locationTable.addCell(createStatCard(
                        entry.getKey(),
                        String.valueOf(entry.getValue()),
                        colors[idx % colors.length]));
                idx++;
                if (idx >= cols) break; // Limit to avoid overflow
            }
            document.add(locationTable);
        }
    }

    private void addReservationsTable(Document document, List<Reservation> reservations) {
        document.add(new Paragraph("Reservation Records (" + reservations.size() + " bookings)")
                .setFontSize(14)
                .setBold()
                .setFontColor(SECONDARY_COLOR)
                .setMarginBottom(10));

        if (reservations.isEmpty()) {
            document.add(new Paragraph("No reservations found for the selected period.")
                    .setFontSize(11)
                    .setFontColor(MUTED_TEXT)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginTop(20)
                    .setMarginBottom(20));
            return;
        }

        // Table with columns
        Table table = new Table(UnitValue.createPercentArray(new float[]{4, 11, 11, 10, 9, 10, 10, 9, 9, 8, 9}))
                .useAllAvailableWidth()
                .setMarginBottom(20);

        // Header row
        String[] headers = {"#", "Booking Code", "Customer", "Vehicle", "Slot", "Start Time", "End Time",
                "Est. Cost", "Final Cost", "Status", "VIP"};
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
        int displayLimit = Math.min(reservations.size(), 200);
        boolean alternate = false;
        for (int i = 0; i < displayLimit; i++) {
            Reservation r = reservations.get(i);
            DeviceRgb rowBg = alternate ? LIGHT_BG : WHITE;
            alternate = !alternate;

            // #
            table.addCell(createDataCell(String.valueOf(i + 1), rowBg, TextAlignment.CENTER));

            // Booking Code
            String bookingCode = r.getReservationCode() != null ? r.getReservationCode() : "N/A";
            if (bookingCode.length() > 18) bookingCode = bookingCode.substring(0, 18) + "...";
            table.addCell(createDataCell(bookingCode, rowBg, TextAlignment.LEFT));

            // Customer
            String customer = "N/A";
            try {
                if (r.getUser() != null && r.getUser().getFullName() != null) {
                    customer = r.getUser().getFullName();
                    if (customer.length() > 15) customer = customer.substring(0, 15) + "...";
                }
            } catch (Exception e) {
                customer = "N/A";
            }
            table.addCell(createDataCell(customer, rowBg, TextAlignment.LEFT));

            // Vehicle
            String vehicle = "N/A";
            try {
                if (r.getVehicle() != null) {
                    vehicle = r.getVehicleLicensePlate() != null ? r.getVehicleLicensePlate() : "N/A";
                }
            } catch (Exception e) {
                vehicle = "N/A";
            }
            table.addCell(createDataCell(vehicle, rowBg, TextAlignment.CENTER));

            // Slot
            String slot = "N/A";
            try {
                slot = r.getSlotNumber() != null ? r.getSlotNumber() : "N/A";
            } catch (Exception e) {
                slot = "N/A";
            }
            table.addCell(createDataCell(slot, rowBg, TextAlignment.CENTER));

            // Start Time
            String startStr = r.getStartTime() != null ? r.getStartTime().format(DATE_ONLY_FORMAT) : "N/A";
            table.addCell(createDataCell(startStr, rowBg, TextAlignment.CENTER));

            // End Time
            String endStr = r.getEndTime() != null ? r.getEndTime().format(DATE_ONLY_FORMAT) : "N/A";
            table.addCell(createDataCell(endStr, rowBg, TextAlignment.CENTER));

            // Estimated Cost
            String estCost = r.getEstimatedCost() != null ? "LKR " + formatAmount(r.getEstimatedCost()) : "N/A";
            table.addCell(createDataCell(estCost, rowBg, TextAlignment.RIGHT));

            // Final Cost
            String finalCost = r.getFinalCost() != null ? "LKR " + formatAmount(r.getFinalCost()) : "Pending";
            table.addCell(createDataCell(finalCost, rowBg, TextAlignment.RIGHT));

            // Status with color
            Cell statusCell = new Cell()
                    .setBackgroundColor(rowBg)
                    .setPadding(6)
                    .setBorder(new SolidBorder(BORDER_COLOR, 0.5f))
                    .setTextAlignment(TextAlignment.CENTER);
            DeviceRgb statusColor = getReservationStatusColor(r.getStatus());
            statusCell.add(new Paragraph(r.getStatus().getDisplayName())
                    .setFontSize(7)
                    .setBold()
                    .setFontColor(statusColor));
            table.addCell(statusCell);

            // VIP indicator
            Cell vipCell = new Cell()
                    .setBackgroundColor(rowBg)
                    .setPadding(6)
                    .setBorder(new SolidBorder(BORDER_COLOR, 0.5f))
                    .setTextAlignment(TextAlignment.CENTER);
            if (r.isVipSection()) {
                vipCell.add(new Paragraph("VIP")
                        .setFontSize(7)
                        .setBold()
                        .setFontColor(new DeviceRgb(255, 152, 0)));
            } else {
                vipCell.add(new Paragraph("-")
                        .setFontSize(7)
                        .setFontColor(MUTED_TEXT));
            }
            table.addCell(vipCell);
        }

        document.add(table);

        if (reservations.size() > displayLimit) {
            document.add(new Paragraph("... and " + (reservations.size() - displayLimit) + " more reservations (showing first " + displayLimit + ")")
                    .setFontSize(9)
                    .setFontColor(MUTED_TEXT)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginBottom(15));
        }

        // Grand total row
        addGrandTotal(document, reservations);
    }

    private void addGrandTotal(Document document, List<Reservation> reservations) {
        BigDecimal totalEstimated = reservations.stream()
                .filter(r -> r.getEstimatedCost() != null)
                .map(Reservation::getEstimatedCost)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalCompleted = reservations.stream()
                .filter(r -> r.getStatus() == ReservationStatus.COMPLETED && r.getFinalCost() != null)
                .map(Reservation::getFinalCost)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalPending = reservations.stream()
                .filter(r -> r.getStatus() == ReservationStatus.CONFIRMED || r.getStatus() == ReservationStatus.IN_PROGRESS)
                .map(r -> r.getEstimatedCost() != null ? r.getEstimatedCost() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Table totalTable = new Table(UnitValue.createPercentArray(new float[]{33, 34, 33}))
                .useAllAvailableWidth()
                .setMarginBottom(10);

        // Completed revenue
        Cell completedCell = new Cell()
                .setBorder(new SolidBorder(SUCCESS_COLOR, 2))
                .setPadding(12)
                .setBackgroundColor(WHITE);
        completedCell.add(new Paragraph("Completed Revenue")
                .setFontSize(10)
                .setFontColor(MUTED_TEXT)
                .setMarginBottom(4));
        completedCell.add(new Paragraph("LKR " + formatAmount(totalCompleted))
                .setFontSize(18)
                .setBold()
                .setFontColor(SUCCESS_COLOR));
        totalTable.addCell(completedCell);

        // Estimated total
        Cell estimatedCell = new Cell()
                .setBorder(new SolidBorder(INFO_COLOR, 2))
                .setPadding(12)
                .setBackgroundColor(WHITE);
        estimatedCell.add(new Paragraph("Total Estimated Cost")
                .setFontSize(10)
                .setFontColor(MUTED_TEXT)
                .setMarginBottom(4));
        estimatedCell.add(new Paragraph("LKR " + formatAmount(totalEstimated))
                .setFontSize(18)
                .setBold()
                .setFontColor(INFO_COLOR));
        totalTable.addCell(estimatedCell);

        // Pending amount
        Cell pendingCell = new Cell()
                .setBorder(new SolidBorder(WARNING_COLOR, 2))
                .setPadding(12)
                .setBackgroundColor(WHITE);
        pendingCell.add(new Paragraph("Active/Pending Revenue")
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

    private DeviceRgb getReservationStatusColor(ReservationStatus status) {
        if (status == null) return MUTED_TEXT;
        switch (status) {
            case CONFIRMED:
                return PRIMARY_COLOR;
            case IN_PROGRESS:
                return INFO_COLOR;
            case COMPLETED:
                return SUCCESS_COLOR;
            case PENDING:
                return WARNING_COLOR;
            case CANCELLED:
                return MUTED_TEXT;
            case NO_SHOW:
                return DANGER_COLOR;
            case LOCATION_UNAVAILABLE:
                return new DeviceRgb(156, 39, 176);
            default:
                return MUTED_TEXT;
        }
    }

    private String formatAmount(BigDecimal amount) {
        if (amount == null) return "0.00";
        return String.format("%,.2f", amount);
    }
}
