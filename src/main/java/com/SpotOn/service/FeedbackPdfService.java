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
import com.SpotOn.dto.FeedbackDTO;
import com.SpotOn.model.Feedback;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class FeedbackPdfService {

    @Autowired
    private FeedbackService feedbackService;

    // Brand colors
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
    private static final DeviceRgb STAR_COLOR = new DeviceRgb(255, 193, 7);

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("MMM dd, yyyy hh:mm a");
    private static final DateTimeFormatter DATE_ONLY_FORMAT = DateTimeFormatter.ofPattern("MMM dd, yyyy");

    // ==================== SINGLE FEEDBACK PDF ====================

    public byte[] generateSingleFeedbackPdf(Long feedbackId) {
        try {
            // Get all feedback and find the one with matching ID
            List<FeedbackDTO> allFeedback = feedbackService.getAllFeedback();
            FeedbackDTO feedback = allFeedback.stream()
                    .filter(f -> f.getId().equals(feedbackId))
                    .findFirst()
                    .orElseThrow(() -> new RuntimeException("Feedback not found with ID: " + feedbackId));

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            PdfWriter writer = new PdfWriter(baos);
            PdfDocument pdfDoc = new PdfDocument(writer);
            Document document = new Document(pdfDoc, PageSize.A4);
            document.setMargins(40, 40, 40, 40);

            // Header
            addReportHeader(document, "Feedback Details", "Feedback #" + feedback.getId());

            // Rating banner
            addRatingBanner(document, feedback);

            // Feedback details card
            addFeedbackDetailsCard(document, feedback);

            // Customer details card
            addCustomerDetailsCard(document, feedback);

            // Comment section
            addCommentSection(document, feedback);

            // Admin response section (if replied)
            if (feedback.getSupportResponse() != null && !feedback.getSupportResponse().trim().isEmpty()) {
                addResponseSection(document, feedback);
            }

            // Footer
            addReportFooter(document);

            document.close();
            return baos.toByteArray();

        } catch (Exception e) {
            throw new RuntimeException("Failed to generate Feedback PDF: " + e.getMessage(), e);
        }
    }

    // ==================== MULTI-FEEDBACK REPORT PDFs ====================

    public byte[] generateDailyFeedbackPdf() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startOfDay = now.toLocalDate().atStartOfDay();
        List<FeedbackDTO> feedback = feedbackService.getFeedbackByDateRange(startOfDay, now);
        String dateStr = now.format(DATE_ONLY_FORMAT);
        return generateFeedbackListPdf(feedback,
                "Daily Feedback Report",
                "All feedback for " + dateStr,
                startOfDay, now);
    }

    public byte[] generateWeeklyFeedbackPdf() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startOfWeek = now.toLocalDate().with(java.time.DayOfWeek.MONDAY).atStartOfDay();
        List<FeedbackDTO> feedback = feedbackService.getFeedbackByDateRange(startOfWeek, now);
        return generateFeedbackListPdf(feedback,
                "Weekly Feedback Report",
                "Feedback from " + startOfWeek.format(DATE_ONLY_FORMAT) + " to " + now.format(DATE_ONLY_FORMAT),
                startOfWeek, now);
    }

    public byte[] generateMonthlyFeedbackPdf() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startOfMonth = now.toLocalDate().withDayOfMonth(1).atStartOfDay();
        List<FeedbackDTO> feedback = feedbackService.getFeedbackByDateRange(startOfMonth, now);
        return generateFeedbackListPdf(feedback,
                "Monthly Feedback Report",
                "Feedback for " + now.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                startOfMonth, now);
    }

    public byte[] generateCustomDateRangeFeedbackPdf(LocalDateTime startDate, LocalDateTime endDate) {
        List<FeedbackDTO> feedback = feedbackService.getFeedbackByDateRange(startDate, endDate);
        return generateFeedbackListPdf(feedback,
                "Custom Period Feedback Report",
                "Feedback from " + startDate.format(DATE_ONLY_FORMAT) + " to " + endDate.format(DATE_ONLY_FORMAT),
                startDate, endDate);
    }

    public byte[] generateAllFeedbackPdf() {
        List<FeedbackDTO> feedback = feedbackService.getAllFeedback();
        return generateFeedbackListPdf(feedback,
                "Complete Feedback History Report",
                "All feedback in the SpotOn system",
                null, null);
    }

    // ==================== CORE REPORT GENERATOR ====================

    private byte[] generateFeedbackListPdf(List<FeedbackDTO> feedbackList, String title, String subtitle,
                                            LocalDateTime startDate, LocalDateTime endDate) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            PdfWriter writer = new PdfWriter(baos);
            PdfDocument pdfDoc = new PdfDocument(writer);
            Document document = new Document(pdfDoc, PageSize.A4.rotate());
            document.setMargins(30, 30, 30, 30);

            // Header
            addReportHeader(document, title, subtitle);

            // Summary statistics
            addFeedbackSummaryStats(document, feedbackList);

            // Rating breakdown
            addRatingBreakdown(document, feedbackList);

            // Feedback table
            addFeedbackTable(document, feedbackList);

            // Footer
            addReportFooter(document);

            document.close();
            return baos.toByteArray();

        } catch (Exception e) {
            throw new RuntimeException("Failed to generate Feedback Report PDF: " + e.getMessage(), e);
        }
    }

    // ==================== HEADER & FOOTER ====================

    private void addReportHeader(Document document, String title, String subtitle) {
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
        brandCell.add(new Paragraph("Support Management System")
                .setFontSize(10)
                .setFontColor(MUTED_TEXT));
        headerTable.addCell(brandCell);

        Cell infoCell = new Cell().setBorder(Border.NO_BORDER)
                .setTextAlignment(TextAlignment.RIGHT);
        infoCell.add(new Paragraph("FEEDBACK REPORT")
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
        leftFooter.add(new Paragraph("SpotOn - Support Management System")
                .setFontSize(8)
                .setFontColor(MUTED_TEXT));
        leftFooter.add(new Paragraph("This is an auto-generated feedback report. For official records only.")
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

    // ==================== SINGLE FEEDBACK COMPONENTS ====================

    private void addRatingBanner(Document document, FeedbackDTO feedback) {
        DeviceRgb ratingColor = getRatingColor(feedback.getRating());
        String starsDisplay = feedback.getStarsDisplay();

        Table bannerTable = new Table(UnitValue.createPercentArray(new float[]{100}))
                .useAllAvailableWidth()
                .setMarginBottom(20);

        Cell bannerCell = new Cell()
                .setBackgroundColor(ratingColor)
                .setPadding(12)
                .setBorder(Border.NO_BORDER)
                .setTextAlignment(TextAlignment.CENTER);
        bannerCell.add(new Paragraph("Rating: " + starsDisplay + " (" + feedback.getRating() + "/5)")
                .setFontSize(16)
                .setBold()
                .setFontColor(WHITE));
        bannerTable.addCell(bannerCell);

        document.add(bannerTable);
    }

    private void addFeedbackDetailsCard(Document document, FeedbackDTO feedback) {
        document.add(new Paragraph("Feedback Details")
                .setFontSize(14)
                .setBold()
                .setFontColor(SECONDARY_COLOR)
                .setMarginBottom(10));

        Table detailTable = new Table(UnitValue.createPercentArray(new float[]{50, 50}))
                .useAllAvailableWidth()
                .setBorder(new SolidBorder(BORDER_COLOR, 1))
                .setMarginBottom(20);

        Cell leftCol = new Cell().setBorder(Border.NO_BORDER).setPadding(16);
        addDetailRow(leftCol, "Title", feedback.getTitle());
        addDetailRow(leftCol, "Category", feedback.getCategory() != null ? feedback.getCategory().getDisplayName() : "N/A");
        addDetailRow(leftCol, "Rating", feedback.getRating() + "/5 " + feedback.getStarsDisplay());
        detailTable.addCell(leftCol);

        Cell rightCol = new Cell().setBorder(Border.NO_BORDER).setPadding(16);
        addDetailRow(rightCol, "Parking Lot", feedback.getParkingLotName() != null ? feedback.getParkingLotName() : "N/A");
        addDetailRow(rightCol, "Slot Number", feedback.getSlotNumber() != null ? feedback.getSlotNumber() : "N/A");
        addDetailRow(rightCol, "Reservation Code", feedback.getReservationCode() != null ? feedback.getReservationCode() : "N/A");
        addDetailRow(rightCol, "Created", feedback.getCreatedAt() != null ? feedback.getCreatedAt().format(DATE_FORMAT) : "N/A");
        detailTable.addCell(rightCol);

        document.add(detailTable);
    }

    private void addCustomerDetailsCard(Document document, FeedbackDTO feedback) {
        document.add(new Paragraph("Customer Information")
                .setFontSize(14)
                .setBold()
                .setFontColor(SECONDARY_COLOR)
                .setMarginBottom(10));

        Table detailTable = new Table(UnitValue.createPercentArray(new float[]{50, 50}))
                .useAllAvailableWidth()
                .setBorder(new SolidBorder(BORDER_COLOR, 1))
                .setMarginBottom(20);

        Cell leftCol = new Cell().setBorder(Border.NO_BORDER).setPadding(16);
        addDetailRow(leftCol, "Name", feedback.getUserName() != null ? feedback.getUserName() : "N/A");
        detailTable.addCell(leftCol);

        Cell rightCol = new Cell().setBorder(Border.NO_BORDER).setPadding(16);
        addDetailRow(rightCol, "Email", feedback.getUserEmail() != null ? feedback.getUserEmail() : "N/A");
        detailTable.addCell(rightCol);

        document.add(detailTable);
    }

    private void addCommentSection(Document document, FeedbackDTO feedback) {
        document.add(new Paragraph("Customer Comment")
                .setFontSize(14)
                .setBold()
                .setFontColor(SECONDARY_COLOR)
                .setMarginBottom(10));

        Table commentTable = new Table(UnitValue.createPercentArray(new float[]{100}))
                .useAllAvailableWidth()
                .setMarginBottom(20);

        Cell commentCell = new Cell()
                .setBorder(new SolidBorder(STAR_COLOR, 1))
                .setPadding(16)
                .setBackgroundColor(LIGHT_BG);
        commentCell.add(new Paragraph(feedback.getComment() != null && !feedback.getComment().trim().isEmpty() 
                ? feedback.getComment() : "No comment provided")
                .setFontSize(11)
                .setFontColor(DARK_TEXT));
        commentTable.addCell(commentCell);

        document.add(commentTable);
    }

    private void addResponseSection(Document document, FeedbackDTO feedback) {
        document.add(new Paragraph("Admin Response")
                .setFontSize(14)
                .setBold()
                .setFontColor(SUCCESS_COLOR)
                .setMarginBottom(10));

        Table responseTable = new Table(UnitValue.createPercentArray(new float[]{100}))
                .useAllAvailableWidth()
                .setMarginBottom(20);

        Cell responseCell = new Cell()
                .setBorder(new SolidBorder(SUCCESS_COLOR, 1))
                .setPadding(16)
                .setBackgroundColor(new DeviceRgb(212, 237, 218));

        responseCell.add(new Paragraph(feedback.getSupportResponse())
                .setFontSize(11)
                .setFontColor(DARK_TEXT));

        // Staff name and date
        String respondedBy = feedback.getSupportStaffName() != null ? feedback.getSupportStaffName() : "Support Staff";
        String respondedAt = feedback.getRespondedAt() != null ? feedback.getRespondedAt().format(DATE_FORMAT) : "-";
        responseCell.add(new Paragraph("Responded by: " + respondedBy + "  |  On: " + respondedAt)
                .setFontSize(9)
                .setFontColor(MUTED_TEXT)
                .setMarginTop(10));

        responseTable.addCell(responseCell);
        document.add(responseTable);
    }

    // ==================== MULTI-FEEDBACK REPORT COMPONENTS ====================

    private void addFeedbackSummaryStats(Document document, List<FeedbackDTO> feedbackList) {
        document.add(new Paragraph("Summary Overview")
                .setFontSize(14)
                .setBold()
                .setFontColor(SECONDARY_COLOR)
                .setMarginBottom(10));

        long totalFeedback = feedbackList.size();
        double avgRating = feedbackList.stream()
                .filter(f -> f.getRating() != null)
                .mapToInt(FeedbackDTO::getRating)
                .average()
                .orElse(0.0);
        long positiveCount = feedbackList.stream().filter(f -> f.getRating() != null && f.getRating() >= 4).count();
        long neutralCount = feedbackList.stream().filter(f -> f.getRating() != null && f.getRating() == 3).count();
        long negativeCount = feedbackList.stream().filter(f -> f.getRating() != null && f.getRating() <= 2).count();

        Table summaryTable = new Table(UnitValue.createPercentArray(new float[]{20, 20, 20, 20, 20}))
                .useAllAvailableWidth()
                .setMarginBottom(20);

        summaryTable.addCell(createStatCard("Total Feedback", String.valueOf(totalFeedback), PRIMARY_COLOR));
        summaryTable.addCell(createStatCard("Average Rating", String.format("%.1f/5", avgRating), STAR_COLOR));
        summaryTable.addCell(createStatCard("Positive (4-5★)", String.valueOf(positiveCount), SUCCESS_COLOR));
        summaryTable.addCell(createStatCard("Neutral (3★)", String.valueOf(neutralCount), WARNING_COLOR));
        summaryTable.addCell(createStatCard("Negative (1-2★)", String.valueOf(negativeCount), DANGER_COLOR));

        document.add(summaryTable);
    }

    private void addRatingBreakdown(Document document, List<FeedbackDTO> feedbackList) {
        if (feedbackList.isEmpty()) return;

        document.add(new Paragraph("Rating Distribution")
                .setFontSize(14)
                .setBold()
                .setFontColor(SECONDARY_COLOR)
                .setMarginBottom(10));

        Table ratingTable = new Table(UnitValue.createPercentArray(new float[]{20, 20, 20, 20, 20}))
                .useAllAvailableWidth()
                .setMarginBottom(10);

        for (int stars = 5; stars >= 1; stars--) {
            final int s = stars;
            long count = feedbackList.stream().filter(f -> f.getRating() != null && f.getRating() == s).count();
            DeviceRgb color = getRatingColor(stars);
            StringBuilder starStr = new StringBuilder();
            for (int i = 0; i < stars; i++) starStr.append("★");
            ratingTable.addCell(createStatCard(starStr + " (" + stars + " Star" + (stars > 1 ? "s" : "") + ")",
                    String.valueOf(count), color));
        }

        document.add(ratingTable);

        // Category breakdown
        document.add(new Paragraph("Category Breakdown")
                .setFontSize(14)
                .setBold()
                .setFontColor(SECONDARY_COLOR)
                .setMarginBottom(10));

        java.util.Map<Feedback.FeedbackCategory, Long> categoryCounts = feedbackList.stream()
                .filter(f -> f.getCategory() != null)
                .collect(Collectors.groupingBy(FeedbackDTO::getCategory, Collectors.counting()));

        if (!categoryCounts.isEmpty()) {
            int cols = Math.min(categoryCounts.size(), 4);
            float[] widths = new float[cols];
            java.util.Arrays.fill(widths, 100f / cols);
            Table categoryTable = new Table(UnitValue.createPercentArray(widths))
                    .useAllAvailableWidth()
                    .setMarginBottom(20);

            DeviceRgb[] colors = {PRIMARY_COLOR, SUCCESS_COLOR, INFO_COLOR, PURPLE_COLOR};
            int idx = 0;
            for (java.util.Map.Entry<Feedback.FeedbackCategory, Long> entry : categoryCounts.entrySet()) {
                categoryTable.addCell(createStatCard(
                        entry.getKey().getDisplayName(),
                        String.valueOf(entry.getValue()),
                        colors[idx % colors.length]));
                idx++;
                if (idx % cols == 0 && idx < categoryCounts.size()) {
                    document.add(categoryTable);
                    int remaining = categoryCounts.size() - idx;
                    int nextCols = Math.min(remaining, 4);
                    float[] nextWidths = new float[nextCols];
                    java.util.Arrays.fill(nextWidths, 100f / nextCols);
                    categoryTable = new Table(UnitValue.createPercentArray(nextWidths))
                            .useAllAvailableWidth()
                            .setMarginBottom(20);
                }
            }
            document.add(categoryTable);
        }
    }

    private void addFeedbackTable(Document document, List<FeedbackDTO> feedbackList) {
        document.add(new Paragraph("Feedback Records (" + feedbackList.size() + " records)")
                .setFontSize(14)
                .setBold()
                .setFontColor(SECONDARY_COLOR)
                .setMarginBottom(10));

        if (feedbackList.isEmpty()) {
            document.add(new Paragraph("No feedback found for the selected period.")
                    .setFontSize(11)
                    .setFontColor(MUTED_TEXT)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginTop(20)
                    .setMarginBottom(20));
            return;
        }

        Table table = new Table(UnitValue.createPercentArray(new float[]{4, 11, 9, 7, 13, 15, 10, 9, 10, 12}))
                .useAllAvailableWidth()
                .setMarginBottom(20);

        String[] headers = {"#", "Parking Lot", "User", "Rating", "Title", "Comment", "Category", "Status", "Reservation", "Date"};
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

        int displayLimit = Math.min(feedbackList.size(), 200);
        boolean alternate = false;
        for (int i = 0; i < displayLimit; i++) {
            FeedbackDTO fb = feedbackList.get(i);
            DeviceRgb rowBg = alternate ? LIGHT_BG : WHITE;
            alternate = !alternate;

            // #
            table.addCell(createDataCell(String.valueOf(i + 1), rowBg, TextAlignment.CENTER));

            // Parking Lot
            String lotName = fb.getParkingLotName() != null ? fb.getParkingLotName() : "N/A";
            if (lotName.length() > 15) lotName = lotName.substring(0, 15) + "...";
            table.addCell(createDataCell(lotName, rowBg, TextAlignment.LEFT));

            // User
            String user = fb.getUserName() != null ? fb.getUserName() : "N/A";
            if (user.length() > 12) user = user.substring(0, 12) + "...";
            table.addCell(createDataCell(user, rowBg, TextAlignment.LEFT));

            // Rating with color
            Cell ratingCell = new Cell()
                    .setBackgroundColor(rowBg)
                    .setPadding(6)
                    .setBorder(new SolidBorder(BORDER_COLOR, 0.5f))
                    .setTextAlignment(TextAlignment.CENTER);
            DeviceRgb ratingColor = getRatingColor(fb.getRating());
            ratingCell.add(new Paragraph(fb.getStarsDisplay())
                    .setFontSize(8)
                    .setBold()
                    .setFontColor(ratingColor));
            table.addCell(ratingCell);

            // Title
            String titleText = fb.getTitle() != null ? fb.getTitle() : "N/A";
            if (titleText.length() > 20) titleText = titleText.substring(0, 20) + "...";
            table.addCell(createDataCell(titleText, rowBg, TextAlignment.LEFT));

            // Comment
            String comment = fb.getComment() != null ? fb.getComment() : "No comment";
            if (comment.length() > 30) comment = comment.substring(0, 30) + "...";
            table.addCell(createDataCell(comment, rowBg, TextAlignment.LEFT));

            // Category
            table.addCell(createDataCell(fb.getCategory() != null ? fb.getCategory().getDisplayName() : "N/A", rowBg, TextAlignment.CENTER));

            // Response Status
            Cell statusCell = new Cell()
                    .setBackgroundColor(rowBg)
                    .setPadding(6)
                    .setBorder(new SolidBorder(BORDER_COLOR, 0.5f))
                    .setTextAlignment(TextAlignment.CENTER);
            if (fb.getHasResponse()) {
                statusCell.add(new Paragraph("Replied")
                        .setFontSize(8)
                        .setBold()
                        .setFontColor(SUCCESS_COLOR));
            } else {
                statusCell.add(new Paragraph("Pending")
                        .setFontSize(8)
                        .setFontColor(WARNING_COLOR));
            }
            table.addCell(statusCell);

            // Reservation
            table.addCell(createDataCell(fb.getReservationCode() != null ? fb.getReservationCode() : "N/A", rowBg, TextAlignment.CENTER));

            // Date
            String dateStr = fb.getCreatedAt() != null ? fb.getCreatedAt().format(DATE_ONLY_FORMAT) : "N/A";
            table.addCell(createDataCell(dateStr, rowBg, TextAlignment.CENTER));
        }

        document.add(table);

        if (feedbackList.size() > displayLimit) {
            document.add(new Paragraph("... and " + (feedbackList.size() - displayLimit) + " more records (showing first " + displayLimit + ")")
                    .setFontSize(9)
                    .setFontColor(MUTED_TEXT)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginBottom(15));
        }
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

    private DeviceRgb getRatingColor(Integer rating) {
        if (rating == null) return MUTED_TEXT;
        switch (rating) {
            case 5: return SUCCESS_COLOR;
            case 4: return INFO_COLOR;
            case 3: return WARNING_COLOR;
            case 2: return new DeviceRgb(253, 126, 20);
            case 1: return DANGER_COLOR;
            default: return MUTED_TEXT;
        }
    }
}
