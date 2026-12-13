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
import com.SpotOn.dto.InquiryDTO;
import com.SpotOn.model.Inquiry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class InquiryPdfService {

    @Autowired
    private InquiryService inquiryService;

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

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("MMM dd, yyyy hh:mm a");
    private static final DateTimeFormatter DATE_ONLY_FORMAT = DateTimeFormatter.ofPattern("MMM dd, yyyy");

    // ==================== SINGLE INQUIRY PDF ====================

    public byte[] generateSingleInquiryPdf(Long inquiryId) {
        try {
            InquiryDTO inquiry = inquiryService.getInquiryById(inquiryId)
                    .orElseThrow(() -> new RuntimeException("Inquiry not found with ID: " + inquiryId));

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            PdfWriter writer = new PdfWriter(baos);
            PdfDocument pdfDoc = new PdfDocument(writer);
            Document document = new Document(pdfDoc, PageSize.A4);
            document.setMargins(40, 40, 40, 40);

            // Header
            addReportHeader(document, "Inquiry Details", "Ticket #" + inquiry.getTicketNumber());

            // Status banner
            addStatusBanner(document, inquiry);

            // Inquiry details card
            addInquiryDetailsCard(document, inquiry);

            // Customer details card
            addCustomerDetailsCard(document, inquiry);

            // Message section
            addMessageSection(document, inquiry);

            // Response section
            if (inquiry.getSupportResponse() != null && !inquiry.getSupportResponse().trim().isEmpty()) {
                addResponseSection(document, inquiry);
            }

            // Footer
            addReportFooter(document);

            document.close();
            return baos.toByteArray();

        } catch (Exception e) {
            throw new RuntimeException("Failed to generate Inquiry PDF: " + e.getMessage(), e);
        }
    }

    // ==================== MULTI-INQUIRY REPORT PDFs ====================

    public byte[] generateDailyInquiriesPdf() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startOfDay = now.toLocalDate().atStartOfDay();
        List<InquiryDTO> inquiries = inquiryService.getInquiriesByDateRange(startOfDay, now);
        String dateStr = now.format(DATE_ONLY_FORMAT);
        return generateInquiryListPdf(inquiries,
                "Daily Inquiry Report",
                "All inquiries for " + dateStr,
                startOfDay, now);
    }

    public byte[] generateWeeklyInquiriesPdf() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startOfWeek = now.toLocalDate().with(java.time.DayOfWeek.MONDAY).atStartOfDay();
        List<InquiryDTO> inquiries = inquiryService.getInquiriesByDateRange(startOfWeek, now);
        return generateInquiryListPdf(inquiries,
                "Weekly Inquiry Report",
                "Inquiries from " + startOfWeek.format(DATE_ONLY_FORMAT) + " to " + now.format(DATE_ONLY_FORMAT),
                startOfWeek, now);
    }

    public byte[] generateMonthlyInquiriesPdf() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startOfMonth = now.toLocalDate().withDayOfMonth(1).atStartOfDay();
        List<InquiryDTO> inquiries = inquiryService.getInquiriesByDateRange(startOfMonth, now);
        return generateInquiryListPdf(inquiries,
                "Monthly Inquiry Report",
                "Inquiries for " + now.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                startOfMonth, now);
    }

    public byte[] generateCustomDateRangeInquiriesPdf(LocalDateTime startDate, LocalDateTime endDate) {
        List<InquiryDTO> inquiries = inquiryService.getInquiriesByDateRange(startDate, endDate);
        return generateInquiryListPdf(inquiries,
                "Custom Period Inquiry Report",
                "Inquiries from " + startDate.format(DATE_ONLY_FORMAT) + " to " + endDate.format(DATE_ONLY_FORMAT),
                startDate, endDate);
    }

    public byte[] generateAllInquiriesPdf() {
        List<InquiryDTO> inquiries = inquiryService.getAllInquiries();
        return generateInquiryListPdf(inquiries,
                "Complete Inquiry History Report",
                "All inquiries in the SpotOn system",
                null, null);
    }

    // ==================== CORE REPORT GENERATOR ====================

    private byte[] generateInquiryListPdf(List<InquiryDTO> inquiries, String title, String subtitle,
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
            addInquirySummaryStats(document, inquiries);

            // Status breakdown
            addStatusBreakdown(document, inquiries);

            // Inquiries table
            addInquiriesTable(document, inquiries);

            // Footer
            addReportFooter(document);

            document.close();
            return baos.toByteArray();

        } catch (Exception e) {
            throw new RuntimeException("Failed to generate Inquiry Report PDF: " + e.getMessage(), e);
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

        // Brand area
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
        infoCell.add(new Paragraph("INQUIRY REPORT")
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
        leftFooter.add(new Paragraph("This is an auto-generated support report. For official records only.")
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

    // ==================== SINGLE INQUIRY COMPONENTS ====================

    private void addStatusBanner(Document document, InquiryDTO inquiry) {
        DeviceRgb statusColor = getInquiryStatusColor(inquiry.getStatus());
        String statusText = inquiry.getStatusDisplayName();

        Table bannerTable = new Table(UnitValue.createPercentArray(new float[]{100}))
                .useAllAvailableWidth()
                .setMarginBottom(20);

        Cell bannerCell = new Cell()
                .setBackgroundColor(statusColor)
                .setPadding(12)
                .setBorder(Border.NO_BORDER)
                .setTextAlignment(TextAlignment.CENTER);
        bannerCell.add(new Paragraph("Inquiry Status: " + statusText.toUpperCase())
                .setFontSize(14)
                .setBold()
                .setFontColor(WHITE));
        bannerTable.addCell(bannerCell);

        document.add(bannerTable);
    }

    private void addInquiryDetailsCard(Document document, InquiryDTO inquiry) {
        document.add(new Paragraph("Inquiry Details")
                .setFontSize(14)
                .setBold()
                .setFontColor(SECONDARY_COLOR)
                .setMarginBottom(10));

        Table detailTable = new Table(UnitValue.createPercentArray(new float[]{50, 50}))
                .useAllAvailableWidth()
                .setBorder(new SolidBorder(BORDER_COLOR, 1))
                .setMarginBottom(20);

        Cell leftCol = new Cell().setBorder(Border.NO_BORDER).setPadding(16);
        addDetailRow(leftCol, "Ticket Number", inquiry.getTicketNumber());
        addDetailRow(leftCol, "Subject", inquiry.getSubject());
        addDetailRow(leftCol, "Category", inquiry.getCategoryDisplayName());
        detailTable.addCell(leftCol);

        Cell rightCol = new Cell().setBorder(Border.NO_BORDER).setPadding(16);
        addDetailRow(rightCol, "Status", inquiry.getStatusDisplayName());
        addDetailRow(rightCol, "Priority", inquiry.getPriorityDisplayName());
        addDetailRow(rightCol, "Created", inquiry.getCreatedAt() != null ? inquiry.getCreatedAt().format(DATE_FORMAT) : "N/A");
        if (inquiry.getUpdatedAt() != null) {
            addDetailRow(rightCol, "Last Updated", inquiry.getUpdatedAt().format(DATE_FORMAT));
        }
        detailTable.addCell(rightCol);

        document.add(detailTable);
    }

    private void addCustomerDetailsCard(Document document, InquiryDTO inquiry) {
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
        addDetailRow(leftCol, "Name", inquiry.getUserName() != null ? inquiry.getUserName() : "N/A");
        addDetailRow(leftCol, "Email", inquiry.getContactEmail() != null ? inquiry.getContactEmail() : (inquiry.getUserEmail() != null ? inquiry.getUserEmail() : "N/A"));
        detailTable.addCell(leftCol);

        Cell rightCol = new Cell().setBorder(Border.NO_BORDER).setPadding(16);
        addDetailRow(rightCol, "Phone", inquiry.getContactPhone() != null ? inquiry.getContactPhone() : "N/A");
        addDetailRow(rightCol, "Related Reservation", inquiry.getRelatedReservationId() != null ? "Res ID: " + inquiry.getRelatedReservationId() : "N/A");
        detailTable.addCell(rightCol);

        document.add(detailTable);
    }

    private void addMessageSection(Document document, InquiryDTO inquiry) {
        document.add(new Paragraph("Customer Message")
                .setFontSize(14)
                .setBold()
                .setFontColor(SECONDARY_COLOR)
                .setMarginBottom(10));

        Table messageTable = new Table(UnitValue.createPercentArray(new float[]{100}))
                .useAllAvailableWidth()
                .setMarginBottom(20);

        Cell messageCell = new Cell()
                .setBorder(new SolidBorder(PRIMARY_COLOR, 1))
                .setPadding(16)
                .setBackgroundColor(LIGHT_BG);
        messageCell.add(new Paragraph(inquiry.getMessage() != null ? inquiry.getMessage() : "No message")
                .setFontSize(11)
                .setFontColor(DARK_TEXT));
        messageTable.addCell(messageCell);

        document.add(messageTable);
    }

    private void addResponseSection(Document document, InquiryDTO inquiry) {
        document.add(new Paragraph("Support Response")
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

        responseCell.add(new Paragraph(inquiry.getSupportResponse())
                .setFontSize(11)
                .setFontColor(DARK_TEXT)
                .setMarginBottom(8));

        String respondedBy = inquiry.getSupportStaffName() != null ? inquiry.getSupportStaffName() : "Support Staff";
        String respondedAt = inquiry.getRespondedAt() != null ? inquiry.getRespondedAt().format(DATE_FORMAT) : "N/A";
        responseCell.add(new Paragraph("Responded by: " + respondedBy + "  |  On: " + respondedAt)
                .setFontSize(9)
                .setFontColor(MUTED_TEXT));

        responseTable.addCell(responseCell);
        document.add(responseTable);
    }

    // ==================== MULTI-INQUIRY REPORT COMPONENTS ====================

    private void addInquirySummaryStats(Document document, List<InquiryDTO> inquiries) {
        document.add(new Paragraph("Summary Overview")
                .setFontSize(14)
                .setBold()
                .setFontColor(SECONDARY_COLOR)
                .setMarginBottom(10));

        long totalInquiries = inquiries.size();
        long openCount = inquiries.stream().filter(i -> i.getStatus() == Inquiry.InquiryStatus.OPEN).count();
        long inProgressCount = inquiries.stream().filter(i -> i.getStatus() == Inquiry.InquiryStatus.IN_PROGRESS).count();
        long resolvedCount = inquiries.stream().filter(i -> i.getStatus() == Inquiry.InquiryStatus.RESOLVED).count();
        long closedCount = inquiries.stream().filter(i -> i.getStatus() == Inquiry.InquiryStatus.CLOSED).count();

        Table summaryTable = new Table(UnitValue.createPercentArray(new float[]{20, 20, 20, 20, 20}))
                .useAllAvailableWidth()
                .setMarginBottom(20);

        summaryTable.addCell(createStatCard("Total Inquiries", String.valueOf(totalInquiries), PRIMARY_COLOR));
        summaryTable.addCell(createStatCard("Open", String.valueOf(openCount), INFO_COLOR));
        summaryTable.addCell(createStatCard("In Progress", String.valueOf(inProgressCount), WARNING_COLOR));
        summaryTable.addCell(createStatCard("Resolved", String.valueOf(resolvedCount), SUCCESS_COLOR));
        summaryTable.addCell(createStatCard("Closed", String.valueOf(closedCount), SECONDARY_COLOR));

        document.add(summaryTable);

        // Priority breakdown
        long urgentCount = inquiries.stream().filter(i -> i.getPriority() == Inquiry.InquiryPriority.URGENT).count();
        long highCount = inquiries.stream().filter(i -> i.getPriority() == Inquiry.InquiryPriority.HIGH).count();
        long mediumCount = inquiries.stream().filter(i -> i.getPriority() == Inquiry.InquiryPriority.MEDIUM).count();
        long lowCount = inquiries.stream().filter(i -> i.getPriority() == Inquiry.InquiryPriority.LOW).count();

        Table priorityTable = new Table(UnitValue.createPercentArray(new float[]{25, 25, 25, 25}))
                .useAllAvailableWidth()
                .setMarginBottom(20);

        priorityTable.addCell(createStatCard("Urgent", String.valueOf(urgentCount), DANGER_COLOR));
        priorityTable.addCell(createStatCard("High", String.valueOf(highCount), new DeviceRgb(253, 126, 20)));
        priorityTable.addCell(createStatCard("Medium", String.valueOf(mediumCount), WARNING_COLOR));
        priorityTable.addCell(createStatCard("Low", String.valueOf(lowCount), MUTED_TEXT));

        document.add(priorityTable);

        // Responded stats
        long respondedCount = inquiries.stream().filter(InquiryDTO::hasResponse).count();
        long awaitingCount = totalInquiries - respondedCount;

        Table responseStats = new Table(UnitValue.createPercentArray(new float[]{50, 50}))
                .useAllAvailableWidth()
                .setMarginBottom(20);

        responseStats.addCell(createStatCard("Responded", String.valueOf(respondedCount), SUCCESS_COLOR));
        responseStats.addCell(createStatCard("Awaiting Response", String.valueOf(awaitingCount), DANGER_COLOR));

        document.add(responseStats);
    }

    private void addStatusBreakdown(Document document, List<InquiryDTO> inquiries) {
        if (inquiries.isEmpty()) return;

        document.add(new Paragraph("Category Breakdown")
                .setFontSize(14)
                .setBold()
                .setFontColor(SECONDARY_COLOR)
                .setMarginBottom(10));

        java.util.Map<Inquiry.InquiryCategory, Long> categoryCounts = inquiries.stream()
                .filter(i -> i.getCategory() != null)
                .collect(Collectors.groupingBy(InquiryDTO::getCategory, Collectors.counting()));

        if (!categoryCounts.isEmpty()) {
            int cols = Math.min(categoryCounts.size(), 5);
            float[] widths = new float[cols];
            java.util.Arrays.fill(widths, 100f / cols);
            Table categoryTable = new Table(UnitValue.createPercentArray(widths))
                    .useAllAvailableWidth()
                    .setMarginBottom(20);

            DeviceRgb[] colors = {PRIMARY_COLOR, SUCCESS_COLOR, WARNING_COLOR, INFO_COLOR, PURPLE_COLOR};
            int idx = 0;
            for (java.util.Map.Entry<Inquiry.InquiryCategory, Long> entry : categoryCounts.entrySet()) {
                categoryTable.addCell(createStatCard(
                        entry.getKey().getDisplayName(),
                        String.valueOf(entry.getValue()),
                        colors[idx % colors.length]));
                idx++;
                if (idx % cols == 0 && idx < categoryCounts.size()) {
                    document.add(categoryTable);
                    int remaining = categoryCounts.size() - idx;
                    int nextCols = Math.min(remaining, 5);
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

    private void addInquiriesTable(Document document, List<InquiryDTO> inquiries) {
        document.add(new Paragraph("Inquiries (" + inquiries.size() + " records)")
                .setFontSize(14)
                .setBold()
                .setFontColor(SECONDARY_COLOR)
                .setMarginBottom(10));

        if (inquiries.isEmpty()) {
            document.add(new Paragraph("No inquiries found for the selected period.")
                    .setFontSize(11)
                    .setFontColor(MUTED_TEXT)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginTop(20)
                    .setMarginBottom(20));
            return;
        }

        Table table = new Table(UnitValue.createPercentArray(new float[]{4, 12, 16, 12, 10, 10, 10, 10, 8, 8}))
                .useAllAvailableWidth()
                .setMarginBottom(20);

        String[] headers = {"#", "Ticket #", "Subject", "User", "Category", "Priority", "Status", "Responded", "Created", "Updated"};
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

        int displayLimit = Math.min(inquiries.size(), 200);
        boolean alternate = false;
        for (int i = 0; i < displayLimit; i++) {
            InquiryDTO inq = inquiries.get(i);
            DeviceRgb rowBg = alternate ? LIGHT_BG : WHITE;
            alternate = !alternate;

            // #
            table.addCell(createDataCell(String.valueOf(i + 1), rowBg, TextAlignment.CENTER));

            // Ticket #
            table.addCell(createDataCell(inq.getTicketNumber() != null ? inq.getTicketNumber() : "N/A", rowBg, TextAlignment.LEFT));

            // Subject
            String subject = inq.getSubject() != null ? inq.getSubject() : "N/A";
            if (subject.length() > 30) subject = subject.substring(0, 30) + "...";
            table.addCell(createDataCell(subject, rowBg, TextAlignment.LEFT));

            // User
            String user = inq.getUserName() != null ? inq.getUserName() : "N/A";
            if (user.length() > 15) user = user.substring(0, 15) + "...";
            table.addCell(createDataCell(user, rowBg, TextAlignment.LEFT));

            // Category
            table.addCell(createDataCell(inq.getCategoryDisplayName(), rowBg, TextAlignment.CENTER));

            // Priority with color
            Cell priorityCell = new Cell()
                    .setBackgroundColor(rowBg)
                    .setPadding(6)
                    .setBorder(new SolidBorder(BORDER_COLOR, 0.5f))
                    .setTextAlignment(TextAlignment.CENTER);
            DeviceRgb priorityColor = getInquiryPriorityColor(inq.getPriority());
            priorityCell.add(new Paragraph(inq.getPriorityDisplayName())
                    .setFontSize(7)
                    .setBold()
                    .setFontColor(priorityColor));
            table.addCell(priorityCell);

            // Status with color
            Cell statusCell = new Cell()
                    .setBackgroundColor(rowBg)
                    .setPadding(6)
                    .setBorder(new SolidBorder(BORDER_COLOR, 0.5f))
                    .setTextAlignment(TextAlignment.CENTER);
            DeviceRgb statusColor = getInquiryStatusColor(inq.getStatus());
            statusCell.add(new Paragraph(inq.getStatusDisplayName())
                    .setFontSize(7)
                    .setBold()
                    .setFontColor(statusColor));
            table.addCell(statusCell);

            // Responded
            Cell respondedCell = new Cell()
                    .setBackgroundColor(rowBg)
                    .setPadding(6)
                    .setBorder(new SolidBorder(BORDER_COLOR, 0.5f))
                    .setTextAlignment(TextAlignment.CENTER);
            if (inq.hasResponse()) {
                respondedCell.add(new Paragraph("Yes")
                        .setFontSize(7)
                        .setBold()
                        .setFontColor(SUCCESS_COLOR));
            } else {
                respondedCell.add(new Paragraph("No")
                        .setFontSize(7)
                        .setFontColor(DANGER_COLOR));
            }
            table.addCell(respondedCell);

            // Created
            String createdStr = inq.getCreatedAt() != null ? inq.getCreatedAt().format(DATE_ONLY_FORMAT) : "N/A";
            table.addCell(createDataCell(createdStr, rowBg, TextAlignment.CENTER));

            // Updated
            String updatedStr = inq.getUpdatedAt() != null ? inq.getUpdatedAt().format(DATE_ONLY_FORMAT) : "N/A";
            table.addCell(createDataCell(updatedStr, rowBg, TextAlignment.CENTER));
        }

        document.add(table);

        if (inquiries.size() > displayLimit) {
            document.add(new Paragraph("... and " + (inquiries.size() - displayLimit) + " more inquiries (showing first " + displayLimit + ")")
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

    private DeviceRgb getInquiryStatusColor(Inquiry.InquiryStatus status) {
        if (status == null) return MUTED_TEXT;
        switch (status) {
            case OPEN: return PRIMARY_COLOR;
            case IN_PROGRESS: return WARNING_COLOR;
            case WAITING_FOR_CUSTOMER: return INFO_COLOR;
            case RESOLVED: return SUCCESS_COLOR;
            case CLOSED: return SECONDARY_COLOR;
            default: return MUTED_TEXT;
        }
    }

    private DeviceRgb getInquiryPriorityColor(Inquiry.InquiryPriority priority) {
        if (priority == null) return MUTED_TEXT;
        switch (priority) {
            case URGENT: return DANGER_COLOR;
            case HIGH: return new DeviceRgb(253, 126, 20);
            case MEDIUM: return WARNING_COLOR;
            case LOW: return MUTED_TEXT;
            default: return MUTED_TEXT;
        }
    }
}
