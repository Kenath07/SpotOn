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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Service
public class LoyaltyPdfService {

    @Autowired
    private LoyaltyManagerService loyaltyManagerService;

    // Brand colors (matching existing PDF services)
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
    private static final DeviceRgb GOLD_COLOR = new DeviceRgb(243, 156, 18);

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("MMM dd, yyyy hh:mm a");
    private static final DateTimeFormatter DATE_ONLY_FORMAT = DateTimeFormatter.ofPattern("MMM dd, yyyy");

    // ==================== TOP BOOKERS PDF ====================

    public byte[] generateTopBookersPdf(String period, int limit) {
        List<Map<String, Object>> topBookers = loyaltyManagerService.getTopBookers(period, limit);
        String periodLabel = getPeriodLabel(period);
        return generateTopBookersListPdf(topBookers,
                periodLabel + " Top Bookers Report",
                "Top bookers ranked by reservation count (" + periodLabel.toLowerCase() + ")");
    }

    private byte[] generateTopBookersListPdf(List<Map<String, Object>> topBookers, String title, String subtitle) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            PdfWriter writer = new PdfWriter(baos);
            PdfDocument pdfDoc = new PdfDocument(writer);
            Document document = new Document(pdfDoc, PageSize.A4.rotate());
            document.setMargins(30, 30, 30, 30);

            // Header
            addReportHeader(document, title, subtitle, "LOYALTY REPORT");

            // Summary statistics
            addTopBookersSummaryStats(document, topBookers);

            // Data Table
            addTopBookersTable(document, topBookers);

            // Footer
            addReportFooter(document);

            document.close();
            return baos.toByteArray();

        } catch (Exception e) {
            throw new RuntimeException("Failed to generate Top Bookers PDF: " + e.getMessage(), e);
        }
    }

    private void addTopBookersSummaryStats(Document document, List<Map<String, Object>> topBookers) {
        document.add(new Paragraph("Summary Overview")
                .setFontSize(14)
                .setBold()
                .setFontColor(SECONDARY_COLOR)
                .setMarginBottom(10));

        long totalBookers = topBookers.size();
        long totalBookings = topBookers.stream()
                .mapToLong(b -> ((Number) b.getOrDefault("bookingCount", 0)).longValue())
                .sum();
        double avgBookings = totalBookers > 0 ? (double) totalBookings / totalBookers : 0;
        long maxBookings = topBookers.stream()
                .mapToLong(b -> ((Number) b.getOrDefault("bookingCount", 0)).longValue())
                .max().orElse(0);

        Table summaryTable = new Table(UnitValue.createPercentArray(new float[]{25, 25, 25, 25}))
                .useAllAvailableWidth()
                .setMarginBottom(20);

        summaryTable.addCell(createStatCard("Total Bookers", String.valueOf(totalBookers), PRIMARY_COLOR));
        summaryTable.addCell(createStatCard("Total Bookings", String.valueOf(totalBookings), SUCCESS_COLOR));
        summaryTable.addCell(createStatCard("Avg Bookings", String.format("%.1f", avgBookings), INFO_COLOR));
        summaryTable.addCell(createStatCard("Max Bookings", String.valueOf(maxBookings), GOLD_COLOR));

        document.add(summaryTable);
    }

    private void addTopBookersTable(Document document, List<Map<String, Object>> topBookers) {
        document.add(new Paragraph("Top Bookers (" + topBookers.size() + " records)")
                .setFontSize(14)
                .setBold()
                .setFontColor(SECONDARY_COLOR)
                .setMarginBottom(10));

        if (topBookers.isEmpty()) {
            document.add(new Paragraph("No bookers found for the selected period.")
                    .setFontSize(11)
                    .setFontColor(MUTED_TEXT)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginTop(20)
                    .setMarginBottom(20));
            return;
        }

        Table table = new Table(UnitValue.createPercentArray(new float[]{8, 25, 20, 30, 17}))
                .useAllAvailableWidth()
                .setMarginBottom(20);

        String[] headers = {"Rank", "Full Name", "Username", "Email", "Bookings"};
        for (String header : headers) {
            Cell headerCell = new Cell()
                    .setBackgroundColor(PRIMARY_COLOR)
                    .setPadding(8)
                    .setBorder(Border.NO_BORDER);
            headerCell.add(new Paragraph(header)
                    .setFontSize(9)
                    .setBold()
                    .setFontColor(WHITE)
                    .setTextAlignment(TextAlignment.CENTER));
            table.addHeaderCell(headerCell);
        }

        int displayLimit = Math.min(topBookers.size(), 200);
        boolean alternate = false;
        for (int i = 0; i < displayLimit; i++) {
            Map<String, Object> booker = topBookers.get(i);
            DeviceRgb rowBg = alternate ? LIGHT_BG : WHITE;
            alternate = !alternate;

            // Rank
            String rankText;
            DeviceRgb rankColor;
            if (i == 0) { rankText = "1st"; rankColor = GOLD_COLOR; }
            else if (i == 1) { rankText = "2nd"; rankColor = new DeviceRgb(149, 165, 166); }
            else if (i == 2) { rankText = "3rd"; rankColor = new DeviceRgb(205, 127, 50); }
            else { rankText = String.valueOf(i + 1); rankColor = DARK_TEXT; }

            Cell rankCell = new Cell()
                    .setBackgroundColor(rowBg)
                    .setPadding(7)
                    .setBorder(new SolidBorder(BORDER_COLOR, 0.5f))
                    .setTextAlignment(TextAlignment.CENTER);
            rankCell.add(new Paragraph(rankText)
                    .setFontSize(9)
                    .setBold()
                    .setFontColor(rankColor));
            table.addCell(rankCell);

            // Full Name
            String fullName = (String) booker.getOrDefault("fullName", "N/A");
            table.addCell(createDataCell(fullName, rowBg, TextAlignment.LEFT));

            // Username
            String username = (String) booker.getOrDefault("username", "N/A");
            table.addCell(createDataCell(username, rowBg, TextAlignment.LEFT));

            // Email
            String email = (String) booker.getOrDefault("email", "N/A");
            table.addCell(createDataCell(email, rowBg, TextAlignment.LEFT));

            // Booking Count
            String bookingCount = String.valueOf(((Number) booker.getOrDefault("bookingCount", 0)).longValue());
            Cell countCell = new Cell()
                    .setBackgroundColor(rowBg)
                    .setPadding(7)
                    .setBorder(new SolidBorder(BORDER_COLOR, 0.5f))
                    .setTextAlignment(TextAlignment.CENTER);
            countCell.add(new Paragraph(bookingCount)
                    .setFontSize(10)
                    .setBold()
                    .setFontColor(PRIMARY_COLOR));
            table.addCell(countCell);
        }

        document.add(table);

        if (topBookers.size() > displayLimit) {
            document.add(new Paragraph("... and " + (topBookers.size() - displayLimit) + " more records (showing first " + displayLimit + ")")
                    .setFontSize(9)
                    .setFontColor(MUTED_TEXT)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginBottom(15));
        }
    }

    // ==================== SINGLE USER POINTS PDF ====================

    public byte[] generateSingleUserPointsPdf(Long userId) {
        Map<String, Object> userInfo = loyaltyManagerService.getUserLoyaltyInfo(userId);
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            PdfWriter writer = new PdfWriter(baos);
            PdfDocument pdfDoc = new PdfDocument(writer);
            Document document = new Document(pdfDoc, PageSize.A4);
            document.setMargins(40, 40, 40, 40);

            String fullName = (String) userInfo.getOrDefault("fullName", "N/A");
            String username = (String) userInfo.getOrDefault("username", "N/A");
            String email = (String) userInfo.getOrDefault("email", "N/A");
            long totalEarned = ((Number) userInfo.getOrDefault("totalEarned", 0)).longValue();
            long totalUsed = ((Number) userInfo.getOrDefault("totalUsed", 0)).longValue();
            long remaining = ((Number) userInfo.getOrDefault("remainingPoints", 0)).longValue();

            // Header
            addReportHeader(document, "User Loyalty Points Details", "Loyalty report for " + fullName, "LOYALTY REPORT");

            // Points Summary Banner
            Table bannerTable = new Table(UnitValue.createPercentArray(new float[]{100}))
                    .useAllAvailableWidth()
                    .setMarginBottom(20);
            Cell bannerCell = new Cell()
                    .setBackgroundColor(PRIMARY_COLOR)
                    .setPadding(14)
                    .setBorder(Border.NO_BORDER)
                    .setTextAlignment(TextAlignment.CENTER);
            bannerCell.add(new Paragraph("Remaining Points: " + remaining)
                    .setFontSize(18)
                    .setBold()
                    .setFontColor(WHITE));
            bannerTable.addCell(bannerCell);
            document.add(bannerTable);

            // User Information Card
            document.add(new Paragraph("User Information")
                    .setFontSize(14)
                    .setBold()
                    .setFontColor(SECONDARY_COLOR)
                    .setMarginBottom(10));

            Table userTable = new Table(UnitValue.createPercentArray(new float[]{50, 50}))
                    .useAllAvailableWidth()
                    .setBorder(new SolidBorder(BORDER_COLOR, 1))
                    .setMarginBottom(20);

            Cell leftCol = new Cell().setBorder(Border.NO_BORDER).setPadding(16);
            addDetailRow(leftCol, "Full Name", fullName);
            addDetailRow(leftCol, "Username", username);
            userTable.addCell(leftCol);

            Cell rightCol = new Cell().setBorder(Border.NO_BORDER).setPadding(16);
            addDetailRow(rightCol, "Email", email);
            addDetailRow(rightCol, "User ID", String.valueOf(userInfo.getOrDefault("userId", "N/A")));
            userTable.addCell(rightCol);

            document.add(userTable);

            // Points Summary Stats
            document.add(new Paragraph("Points Summary")
                    .setFontSize(14)
                    .setBold()
                    .setFontColor(SECONDARY_COLOR)
                    .setMarginBottom(10));

            Table summaryTable = new Table(UnitValue.createPercentArray(new float[]{33, 33, 34}))
                    .useAllAvailableWidth()
                    .setMarginBottom(20);

            summaryTable.addCell(createStatCard("Total Earned", String.valueOf(totalEarned), SUCCESS_COLOR));
            summaryTable.addCell(createStatCard("Total Used", String.valueOf(totalUsed), WARNING_COLOR));
            summaryTable.addCell(createStatCard("Remaining", String.valueOf(remaining), PRIMARY_COLOR));

            document.add(summaryTable);

            // Points History from the points-tracking data
            List<Map<String, Object>> allHistory = loyaltyManagerService.getAllLoyaltyPointsHistory();
            List<Map<String, Object>> userHistory = allHistory.stream()
                    .filter(p -> userId.equals(p.get("userId")))
                    .collect(java.util.stream.Collectors.toList());

            if (!userHistory.isEmpty()) {
                document.add(new Paragraph("Points Activity History")
                        .setFontSize(14)
                        .setBold()
                        .setFontColor(SECONDARY_COLOR)
                        .setMarginBottom(10));

                Table histTable = new Table(UnitValue.createPercentArray(new float[]{8, 18, 18, 18, 18, 20}))
                        .useAllAvailableWidth()
                        .setMarginBottom(20);

                String[] headers = {"#", "Given", "Used", "Remaining", "Reason", "Date"};
                for (String header : headers) {
                    Cell headerCell = new Cell()
                            .setBackgroundColor(PRIMARY_COLOR)
                            .setPadding(8)
                            .setBorder(Border.NO_BORDER);
                    headerCell.add(new Paragraph(header)
                            .setFontSize(9)
                            .setBold()
                            .setFontColor(WHITE)
                            .setTextAlignment(TextAlignment.CENTER));
                    histTable.addHeaderCell(headerCell);
                }

                boolean alternate = false;
                for (int i = 0; i < userHistory.size(); i++) {
                    Map<String, Object> point = userHistory.get(i);
                    DeviceRgb rowBg = alternate ? LIGHT_BG : WHITE;
                    alternate = !alternate;

                    histTable.addCell(createDataCell(String.valueOf(i + 1), rowBg, TextAlignment.CENTER));

                    Cell givenCell = new Cell()
                            .setBackgroundColor(rowBg)
                            .setPadding(6)
                            .setBorder(new SolidBorder(BORDER_COLOR, 0.5f))
                            .setTextAlignment(TextAlignment.CENTER);
                    givenCell.add(new Paragraph(String.valueOf(((Number) point.getOrDefault("totalPoints", 0)).longValue()))
                            .setFontSize(9).setBold().setFontColor(SUCCESS_COLOR));
                    histTable.addCell(givenCell);

                    Cell usedCell = new Cell()
                            .setBackgroundColor(rowBg)
                            .setPadding(6)
                            .setBorder(new SolidBorder(BORDER_COLOR, 0.5f))
                            .setTextAlignment(TextAlignment.CENTER);
                    usedCell.add(new Paragraph(String.valueOf(((Number) point.getOrDefault("usedPoints", 0)).longValue()))
                            .setFontSize(9).setFontColor(GOLD_COLOR));
                    histTable.addCell(usedCell);

                    Cell remCell = new Cell()
                            .setBackgroundColor(rowBg)
                            .setPadding(6)
                            .setBorder(new SolidBorder(BORDER_COLOR, 0.5f))
                            .setTextAlignment(TextAlignment.CENTER);
                    remCell.add(new Paragraph(String.valueOf(((Number) point.getOrDefault("remainingPoints", 0)).longValue()))
                            .setFontSize(9).setBold().setFontColor(PRIMARY_COLOR));
                    histTable.addCell(remCell);

                    String reason = (String) point.getOrDefault("pointsReason", "N/A");
                    String displayReason = "ADMIN_AWARDED".equals(reason) ? "Awarded" : "BOOKING_EARNED".equals(reason) ? "Booking" : reason;
                    DeviceRgb reasonColor = "ADMIN_AWARDED".equals(reason) ? PURPLE_COLOR : "BOOKING_EARNED".equals(reason) ? PRIMARY_COLOR : MUTED_TEXT;
                    Cell reasonCell = new Cell()
                            .setBackgroundColor(rowBg)
                            .setPadding(6)
                            .setBorder(new SolidBorder(BORDER_COLOR, 0.5f))
                            .setTextAlignment(TextAlignment.CENTER);
                    reasonCell.add(new Paragraph(displayReason)
                            .setFontSize(9).setBold().setFontColor(reasonColor));
                    histTable.addCell(reasonCell);

                    LocalDateTime createdAt = (LocalDateTime) point.get("createdAt");
                    String dateStr = createdAt != null ? createdAt.format(DATE_FORMAT) : "N/A";
                    histTable.addCell(createDataCell(dateStr, rowBg, TextAlignment.CENTER));
                }

                document.add(histTable);
            }

            // Footer
            addReportFooter(document);

            document.close();
            return baos.toByteArray();

        } catch (Exception e) {
            throw new RuntimeException("Failed to generate User Loyalty PDF: " + e.getMessage(), e);
        }
    }

    // ==================== POINTS TRACKING PDF ====================

    public byte[] generateDailyPointsPdf() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startOfDay = now.toLocalDate().atStartOfDay();
        List<Map<String, Object>> points = loyaltyManagerService.getLoyaltyPointsHistoryByDateRange(startOfDay, now);
        String dateStr = now.format(DATE_ONLY_FORMAT);
        return generatePointsListPdf(points,
                "Daily Points Tracking Report",
                "All loyalty points activity for " + dateStr,
                startOfDay, now);
    }

    public byte[] generateWeeklyPointsPdf() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startOfWeek = now.toLocalDate().with(DayOfWeek.MONDAY).atStartOfDay();
        List<Map<String, Object>> points = loyaltyManagerService.getLoyaltyPointsHistoryByDateRange(startOfWeek, now);
        return generatePointsListPdf(points,
                "Weekly Points Tracking Report",
                "Points activity from " + startOfWeek.format(DATE_ONLY_FORMAT) + " to " + now.format(DATE_ONLY_FORMAT),
                startOfWeek, now);
    }

    public byte[] generateMonthlyPointsPdf() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startOfMonth = now.toLocalDate().withDayOfMonth(1).atStartOfDay();
        List<Map<String, Object>> points = loyaltyManagerService.getLoyaltyPointsHistoryByDateRange(startOfMonth, now);
        return generatePointsListPdf(points,
                "Monthly Points Tracking Report",
                "Points activity for " + now.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                startOfMonth, now);
    }

    public byte[] generateCustomDateRangePointsPdf(LocalDateTime startDate, LocalDateTime endDate) {
        List<Map<String, Object>> points = loyaltyManagerService.getLoyaltyPointsHistoryByDateRange(startDate, endDate);
        return generatePointsListPdf(points,
                "Custom Period Points Tracking Report",
                "Points activity from " + startDate.format(DATE_ONLY_FORMAT) + " to " + endDate.format(DATE_ONLY_FORMAT),
                startDate, endDate);
    }

    public byte[] generateAllPointsPdf() {
        List<Map<String, Object>> points = loyaltyManagerService.getAllLoyaltyPointsHistory();
        return generatePointsListPdf(points,
                "Complete Points Tracking History",
                "All loyalty points records in the SpotOn system",
                null, null);
    }

    private byte[] generatePointsListPdf(List<Map<String, Object>> pointsList, String title, String subtitle,
                                          LocalDateTime startDate, LocalDateTime endDate) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            PdfWriter writer = new PdfWriter(baos);
            PdfDocument pdfDoc = new PdfDocument(writer);
            Document document = new Document(pdfDoc, PageSize.A4.rotate());
            document.setMargins(30, 30, 30, 30);

            // Header
            addReportHeader(document, title, subtitle, "LOYALTY REPORT");

            // Summary statistics
            addPointsSummaryStats(document, pointsList);

            // Reason breakdown
            addReasonBreakdown(document, pointsList);

            // Data Table
            addPointsTable(document, pointsList);

            // Footer
            addReportFooter(document);

            document.close();
            return baos.toByteArray();

        } catch (Exception e) {
            throw new RuntimeException("Failed to generate Points Tracking PDF: " + e.getMessage(), e);
        }
    }

    private void addPointsSummaryStats(Document document, List<Map<String, Object>> pointsList) {
        document.add(new Paragraph("Summary Overview")
                .setFontSize(14)
                .setBold()
                .setFontColor(SECONDARY_COLOR)
                .setMarginBottom(10));

        long totalRecords = pointsList.size();
        long totalPointsGiven = pointsList.stream()
                .mapToLong(p -> ((Number) p.getOrDefault("totalPoints", 0)).longValue())
                .sum();
        long totalPointsUsed = pointsList.stream()
                .mapToLong(p -> ((Number) p.getOrDefault("usedPoints", 0)).longValue())
                .sum();
        long totalPointsRemaining = pointsList.stream()
                .mapToLong(p -> ((Number) p.getOrDefault("remainingPoints", 0)).longValue())
                .sum();

        Table summaryTable = new Table(UnitValue.createPercentArray(new float[]{25, 25, 25, 25}))
                .useAllAvailableWidth()
                .setMarginBottom(20);

        summaryTable.addCell(createStatCard("Total Records", String.valueOf(totalRecords), PRIMARY_COLOR));
        summaryTable.addCell(createStatCard("Points Given", String.valueOf(totalPointsGiven), SUCCESS_COLOR));
        summaryTable.addCell(createStatCard("Points Used", String.valueOf(totalPointsUsed), WARNING_COLOR));
        summaryTable.addCell(createStatCard("Points Remaining", String.valueOf(totalPointsRemaining), INFO_COLOR));

        document.add(summaryTable);
    }

    private void addReasonBreakdown(Document document, List<Map<String, Object>> pointsList) {
        if (pointsList.isEmpty()) return;

        document.add(new Paragraph("Points Source Breakdown")
                .setFontSize(14)
                .setBold()
                .setFontColor(SECONDARY_COLOR)
                .setMarginBottom(10));

        long adminAwarded = pointsList.stream()
                .filter(p -> "ADMIN_AWARDED".equalsIgnoreCase((String) p.getOrDefault("pointsReason", "")))
                .count();
        long bookingEarned = pointsList.stream()
                .filter(p -> "BOOKING_EARNED".equalsIgnoreCase((String) p.getOrDefault("pointsReason", "")))
                .count();
        long otherReasons = pointsList.size() - adminAwarded - bookingEarned;

        long adminPoints = pointsList.stream()
                .filter(p -> "ADMIN_AWARDED".equalsIgnoreCase((String) p.getOrDefault("pointsReason", "")))
                .mapToLong(p -> ((Number) p.getOrDefault("totalPoints", 0)).longValue())
                .sum();
        long bookingPoints = pointsList.stream()
                .filter(p -> "BOOKING_EARNED".equalsIgnoreCase((String) p.getOrDefault("pointsReason", "")))
                .mapToLong(p -> ((Number) p.getOrDefault("totalPoints", 0)).longValue())
                .sum();

        int cols = otherReasons > 0 ? 3 : 2;
        float[] widths = new float[cols];
        java.util.Arrays.fill(widths, 100f / cols);
        Table reasonTable = new Table(UnitValue.createPercentArray(widths))
                .useAllAvailableWidth()
                .setMarginBottom(20);

        reasonTable.addCell(createStatCard("Admin Awarded (" + adminAwarded + ")",
                adminPoints + " pts", PURPLE_COLOR));
        reasonTable.addCell(createStatCard("Booking Earned (" + bookingEarned + ")",
                bookingPoints + " pts", PRIMARY_COLOR));
        if (otherReasons > 0) {
            reasonTable.addCell(createStatCard("Other (" + otherReasons + ")",
                    "—", MUTED_TEXT));
        }

        document.add(reasonTable);
    }

    private void addPointsTable(Document document, List<Map<String, Object>> pointsList) {
        document.add(new Paragraph("Points Records (" + pointsList.size() + " records)")
                .setFontSize(14)
                .setBold()
                .setFontColor(SECONDARY_COLOR)
                .setMarginBottom(10));

        if (pointsList.isEmpty()) {
            document.add(new Paragraph("No loyalty points records found for the selected period.")
                    .setFontSize(11)
                    .setFontColor(MUTED_TEXT)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginTop(20)
                    .setMarginBottom(20));
            return;
        }

        Table table = new Table(UnitValue.createPercentArray(new float[]{5, 14, 12, 18, 10, 10, 10, 10, 11}))
                .useAllAvailableWidth()
                .setMarginBottom(20);

        String[] headers = {"#", "Full Name", "Username", "Email", "Given", "Used", "Remaining", "Reason", "Date"};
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

        int displayLimit = Math.min(pointsList.size(), 200);
        boolean alternate = false;
        for (int i = 0; i < displayLimit; i++) {
            Map<String, Object> point = pointsList.get(i);
            DeviceRgb rowBg = alternate ? LIGHT_BG : WHITE;
            alternate = !alternate;

            // #
            table.addCell(createDataCell(String.valueOf(i + 1), rowBg, TextAlignment.CENTER));

            // Full Name
            String fullName = (String) point.getOrDefault("fullName", "N/A");
            if (fullName.length() > 18) fullName = fullName.substring(0, 18) + "...";
            table.addCell(createDataCell(fullName, rowBg, TextAlignment.LEFT));

            // Username
            String username = (String) point.getOrDefault("username", "N/A");
            if (username.length() > 15) username = username.substring(0, 15) + "...";
            table.addCell(createDataCell(username, rowBg, TextAlignment.LEFT));

            // Email
            String email = (String) point.getOrDefault("email", "N/A");
            if (email.length() > 22) email = email.substring(0, 22) + "...";
            table.addCell(createDataCell(email, rowBg, TextAlignment.LEFT));

            // Points Given
            String totalPoints = String.valueOf(((Number) point.getOrDefault("totalPoints", 0)).longValue());
            Cell givenCell = new Cell()
                    .setBackgroundColor(rowBg)
                    .setPadding(6)
                    .setBorder(new SolidBorder(BORDER_COLOR, 0.5f))
                    .setTextAlignment(TextAlignment.CENTER);
            givenCell.add(new Paragraph(totalPoints)
                    .setFontSize(8)
                    .setBold()
                    .setFontColor(SUCCESS_COLOR));
            table.addCell(givenCell);

            // Points Used
            String usedPoints = String.valueOf(((Number) point.getOrDefault("usedPoints", 0)).longValue());
            Cell usedCell = new Cell()
                    .setBackgroundColor(rowBg)
                    .setPadding(6)
                    .setBorder(new SolidBorder(BORDER_COLOR, 0.5f))
                    .setTextAlignment(TextAlignment.CENTER);
            usedCell.add(new Paragraph(usedPoints)
                    .setFontSize(8)
                    .setFontColor(GOLD_COLOR));
            table.addCell(usedCell);

            // Points Remaining
            String remainingPoints = String.valueOf(((Number) point.getOrDefault("remainingPoints", 0)).longValue());
            Cell remainingCell = new Cell()
                    .setBackgroundColor(rowBg)
                    .setPadding(6)
                    .setBorder(new SolidBorder(BORDER_COLOR, 0.5f))
                    .setTextAlignment(TextAlignment.CENTER);
            remainingCell.add(new Paragraph(remainingPoints)
                    .setFontSize(8)
                    .setBold()
                    .setFontColor(PRIMARY_COLOR));
            table.addCell(remainingCell);

            // Reason
            String reason = (String) point.getOrDefault("pointsReason", "N/A");
            String displayReason;
            DeviceRgb reasonColor;
            if ("ADMIN_AWARDED".equals(reason)) {
                displayReason = "Awarded";
                reasonColor = PURPLE_COLOR;
            } else if ("BOOKING_EARNED".equals(reason)) {
                displayReason = "Booking";
                reasonColor = PRIMARY_COLOR;
            } else {
                displayReason = reason;
                reasonColor = MUTED_TEXT;
            }
            Cell reasonCell = new Cell()
                    .setBackgroundColor(rowBg)
                    .setPadding(6)
                    .setBorder(new SolidBorder(BORDER_COLOR, 0.5f))
                    .setTextAlignment(TextAlignment.CENTER);
            reasonCell.add(new Paragraph(displayReason)
                    .setFontSize(8)
                    .setBold()
                    .setFontColor(reasonColor));
            table.addCell(reasonCell);

            // Date
            LocalDateTime createdAt = (LocalDateTime) point.get("createdAt");
            String dateStr = createdAt != null ? createdAt.format(DATE_ONLY_FORMAT) : "N/A";
            table.addCell(createDataCell(dateStr, rowBg, TextAlignment.CENTER));
        }

        document.add(table);

        if (pointsList.size() > displayLimit) {
            document.add(new Paragraph("... and " + (pointsList.size() - displayLimit) + " more records (showing first " + displayLimit + ")")
                    .setFontSize(9)
                    .setFontColor(MUTED_TEXT)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginBottom(15));
        }
    }

    // ==================== HEADER & FOOTER ====================

    private void addReportHeader(Document document, String title, String subtitle, String reportType) {
        Div accentBar = new Div()
                .setBackgroundColor(PRIMARY_COLOR)
                .setHeight(4)
                .setWidth(UnitValue.createPercentValue(100))
                .setMarginBottom(20);
        document.add(accentBar);

        Table headerTable = new Table(UnitValue.createPercentArray(new float[]{60, 40}))
                .useAllAvailableWidth()
                .setMarginBottom(5);

        Cell brandCell = new Cell().setBorder(Border.NO_BORDER);
        brandCell.add(new Paragraph("SpotOn")
                .setFontSize(28)
                .setBold()
                .setFontColor(PRIMARY_COLOR)
                .setMarginBottom(2));
        brandCell.add(new Paragraph("Loyalty Management System")
                .setFontSize(10)
                .setFontColor(MUTED_TEXT));
        headerTable.addCell(brandCell);

        Cell infoCell = new Cell().setBorder(Border.NO_BORDER)
                .setTextAlignment(TextAlignment.RIGHT);
        infoCell.add(new Paragraph(reportType)
                .setFontSize(10)
                .setBold()
                .setFontColor(MUTED_TEXT)
                .setMarginBottom(2));
        infoCell.add(new Paragraph(LocalDateTime.now().format(DATE_FORMAT))
                .setFontSize(9)
                .setFontColor(MUTED_TEXT));
        headerTable.addCell(infoCell);

        document.add(headerTable);

        addDivider(document);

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
        leftFooter.add(new Paragraph("SpotOn - Loyalty Management System")
                .setFontSize(8)
                .setFontColor(MUTED_TEXT));
        leftFooter.add(new Paragraph("This is an auto-generated loyalty report. For official records only.")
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

    // ==================== HELPER METHODS ====================

    private Cell createStatCard(String label, String value, DeviceRgb accentColor) {
        Cell cell = new Cell()
                .setBorder(new SolidBorder(BORDER_COLOR, 1))
                .setPadding(10)
                .setBackgroundColor(WHITE);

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

    private String getPeriodLabel(String period) {
        switch (period.toLowerCase()) {
            case "daily": return "Daily";
            case "weekly": return "Weekly";
            case "monthly": return "Monthly";
            case "yearly": return "Yearly";
            case "all": return "All Time";
            default: return "All Time";
        }
    }
}
