package com.SpotOn.service;

import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.*;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import com.itextpdf.layout.properties.VerticalAlignment;
import com.SpotOn.model.ParkingLot;
import com.SpotOn.model.ParkingSlot;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ParkingLotPdfService {

    @Autowired
    private ParkingLotService parkingLotService;

    @Lazy
    @Autowired
    private ParkingSlotService parkingSlotService;

    // Brand colors
    private static final DeviceRgb PRIMARY_COLOR = new DeviceRgb(0, 123, 255);
    private static final DeviceRgb SECONDARY_COLOR = new DeviceRgb(73, 80, 87);
    private static final DeviceRgb SUCCESS_COLOR = new DeviceRgb(40, 167, 69);
    private static final DeviceRgb WARNING_COLOR = new DeviceRgb(255, 193, 7);
    private static final DeviceRgb DANGER_COLOR = new DeviceRgb(220, 53, 69);
    private static final DeviceRgb LIGHT_BG = new DeviceRgb(248, 249, 250);
    private static final DeviceRgb BORDER_COLOR = new DeviceRgb(233, 236, 239);
    private static final DeviceRgb WHITE = new DeviceRgb(255, 255, 255);
    private static final DeviceRgb DARK_TEXT = new DeviceRgb(33, 37, 41);
    private static final DeviceRgb MUTED_TEXT = new DeviceRgb(108, 117, 125);

    private static final DeviceRgb VIP_COLOR = new DeviceRgb(255, 193, 7);
    private static final DeviceRgb BLOCK_A_COLOR = new DeviceRgb(40, 167, 69);
    private static final DeviceRgb BLOCK_B_COLOR = new DeviceRgb(0, 123, 255);
    private static final DeviceRgb INFO_COLOR = new DeviceRgb(23, 162, 184);

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("MMM dd, yyyy hh:mm a");
    private static final DateTimeFormatter DATE_ONLY_FORMAT = DateTimeFormatter.ofPattern("MMM dd, yyyy");

    /**
     * Generate PDF report for ALL parking lots
     */
    public byte[] generateAllLotsPdf() {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            PdfWriter writer = new PdfWriter(baos);
            PdfDocument pdfDoc = new PdfDocument(writer);
            Document document = new Document(pdfDoc, PageSize.A4);
            document.setMargins(40, 40, 40, 40);

            List<ParkingLot> lots = parkingLotService.getAllParkingLots();

            // Header
            addReportHeader(document, "All Parking Lots Report",
                    "Complete overview of all parking lots in the SpotOn system");

            // Summary stats
            addAllLotsSummary(document, lots);

            // Lots table
            addAllLotsTable(document, lots);

            // Footer
            addReportFooter(document);

            document.close();
            return baos.toByteArray();

        } catch (Exception e) {
            throw new RuntimeException("Failed to generate All Lots PDF: " + e.getMessage(), e);
        }
    }

    /**
     * Generate detailed PDF report for a SINGLE parking lot
     */
    public byte[] generateSingleLotPdf(Long lotId) {
        try {
            ParkingLot lot = parkingLotService.getParkingLotById(lotId)
                    .orElseThrow(() -> new RuntimeException("Parking lot not found with ID: " + lotId));

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            PdfWriter writer = new PdfWriter(baos);
            PdfDocument pdfDoc = new PdfDocument(writer);
            Document document = new Document(pdfDoc, PageSize.A4);
            document.setMargins(40, 40, 40, 40);

            // Header
            addReportHeader(document, lot.getLotName() + " - Lot Report",
                    "Detailed report for parking lot at " + lot.getLocation());

            // Lot detail card
            addLotDetailCard(document, lot);

            // Slot statistics
            ParkingSlotService.SlotStatistics stats = parkingSlotService.getSlotStatistics(lotId);
            addSlotStatisticsSection(document, stats);

            // Slot breakdown table
            List<ParkingSlot> slots = parkingSlotService.getSlotsByLotId(lotId);
            if (!slots.isEmpty()) {
                addSlotBreakdownTable(document, slots);
            }

            // Footer
            addReportFooter(document);

            document.close();
            return baos.toByteArray();

        } catch (Exception e) {
            throw new RuntimeException("Failed to generate Lot PDF: " + e.getMessage(), e);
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
        brandCell.add(new Paragraph("Parking Management System")
                .setFontSize(10)
                .setFontColor(MUTED_TEXT));
        headerTable.addCell(brandCell);

        // Right side - Report info
        Cell infoCell = new Cell().setBorder(Border.NO_BORDER)
                .setTextAlignment(TextAlignment.RIGHT);
        infoCell.add(new Paragraph("REPORT")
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
        leftFooter.add(new Paragraph("SpotOn - Parking Management System")
                .setFontSize(8)
                .setFontColor(MUTED_TEXT));
        leftFooter.add(new Paragraph("This is an auto-generated report.")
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

    // ==================== ALL LOTS PDF COMPONENTS ====================

    private void addAllLotsSummary(Document document, List<ParkingLot> lots) {
        document.add(new Paragraph("Summary")
                .setFontSize(14)
                .setBold()
                .setFontColor(SECONDARY_COLOR)
                .setMarginBottom(10));

        long totalLots = lots.size();
        long activeLots = lots.stream().filter(l -> Boolean.TRUE.equals(l.getIsActive())).count();
        long totalCapacity = lots.stream().mapToInt(ParkingLot::getTotalSlots).sum();
        long totalAvailable = lots.stream().mapToInt(ParkingLot::getAvailableSlots).sum();
        long totalOccupied = totalCapacity - totalAvailable;

        // Summary cards using a table
        Table summaryTable = new Table(UnitValue.createPercentArray(new float[]{25, 25, 25, 25}))
                .useAllAvailableWidth()
                .setMarginBottom(20);

        summaryTable.addCell(createStatCard("Total Lots", String.valueOf(totalLots), PRIMARY_COLOR));
        summaryTable.addCell(createStatCard("Active Lots", String.valueOf(activeLots), SUCCESS_COLOR));
        summaryTable.addCell(createStatCard("Total Capacity", String.valueOf(totalCapacity), SECONDARY_COLOR));
        summaryTable.addCell(createStatCard("Occupied Slots", String.valueOf(totalOccupied), WARNING_COLOR));

        document.add(summaryTable);
    }

    private Cell createStatCard(String label, String value, DeviceRgb accentColor) {
        Cell cell = new Cell()
                .setBorder(new SolidBorder(BORDER_COLOR, 1))
                .setBorderRadius(new com.itextpdf.layout.properties.BorderRadius(6))
                .setPadding(12)
                .setBackgroundColor(WHITE);

        // Accent top line
        Div accent = new Div()
                .setBackgroundColor(accentColor)
                .setHeight(3)
                .setWidth(UnitValue.createPercentValue(40))
                .setMarginBottom(8);
        cell.add(accent);

        cell.add(new Paragraph(value)
                .setFontSize(22)
                .setBold()
                .setFontColor(DARK_TEXT)
                .setMarginBottom(2));
        cell.add(new Paragraph(label)
                .setFontSize(9)
                .setFontColor(MUTED_TEXT));

        return cell;
    }

    private void addAllLotsTable(Document document, List<ParkingLot> lots) {
        document.add(new Paragraph("Parking Lots Details")
                .setFontSize(14)
                .setBold()
                .setFontColor(SECONDARY_COLOR)
                .setMarginBottom(10));

        if (lots.isEmpty()) {
            document.add(new Paragraph("No parking lots found in the system.")
                    .setFontSize(11)
                    .setFontColor(MUTED_TEXT)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginTop(20));
            return;
        }

        // Table header
        Table table = new Table(UnitValue.createPercentArray(new float[]{5, 20, 15, 12, 10, 12, 12, 14}))
                .useAllAvailableWidth()
                .setMarginBottom(20);

        // Header row
        String[] headers = {"#", "Lot Name", "Location", "Floor", "Slots", "Available", "Status", "Created"};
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

        // Data rows
        int index = 1;
        boolean alternate = false;
        for (ParkingLot lot : lots) {
            DeviceRgb rowBg = alternate ? LIGHT_BG : WHITE;
            alternate = !alternate;

            // #
            table.addCell(createDataCell(String.valueOf(index++), rowBg, TextAlignment.CENTER));

            // Lot Name
            Cell nameCell = new Cell()
                    .setBackgroundColor(rowBg)
                    .setPadding(8)
                    .setBorder(new SolidBorder(BORDER_COLOR, 0.5f));
            nameCell.add(new Paragraph(lot.getLotName())
                    .setFontSize(9)
                    .setBold()
                    .setFontColor(DARK_TEXT));
            if (lot.getDescription() != null && !lot.getDescription().isEmpty()) {
                nameCell.add(new Paragraph(lot.getDescription())
                        .setFontSize(7)
                        .setFontColor(MUTED_TEXT));
            }
            table.addCell(nameCell);

            // Location
            table.addCell(createDataCell(lot.getLocation(), rowBg, TextAlignment.LEFT));

            // Floor
            table.addCell(createDataCell(lot.getFloorLevel(), rowBg, TextAlignment.CENTER));

            // Total slots
            table.addCell(createDataCell(String.valueOf(lot.getTotalSlots()), rowBg, TextAlignment.CENTER));

            // Available slots
            Cell availCell = new Cell()
                    .setBackgroundColor(rowBg)
                    .setPadding(8)
                    .setBorder(new SolidBorder(BORDER_COLOR, 0.5f))
                    .setTextAlignment(TextAlignment.CENTER);
            Paragraph availPara = new Paragraph(String.valueOf(lot.getAvailableSlots()))
                    .setFontSize(10)
                    .setBold()
                    .setFontColor(lot.getAvailableSlots() > 0 ? SUCCESS_COLOR : DANGER_COLOR);
            availCell.add(availPara);
            table.addCell(availCell);

            // Status
            Cell statusCell = new Cell()
                    .setBackgroundColor(rowBg)
                    .setPadding(8)
                    .setBorder(new SolidBorder(BORDER_COLOR, 0.5f))
                    .setTextAlignment(TextAlignment.CENTER);
            DeviceRgb statusColor = getStatusColor(lot);
            String statusText = Boolean.TRUE.equals(lot.getIsActive()) ? "Active" : "Inactive";
            statusCell.add(new Paragraph(statusText)
                    .setFontSize(8)
                    .setBold()
                    .setFontColor(statusColor));
            statusCell.add(new Paragraph(lot.getLotStatus().getDisplayName())
                    .setFontSize(7)
                    .setFontColor(MUTED_TEXT));
            table.addCell(statusCell);

            // Created date
            String createdStr = lot.getCreatedAt() != null
                    ? lot.getCreatedAt().format(DATE_ONLY_FORMAT) : "N/A";
            table.addCell(createDataCell(createdStr, rowBg, TextAlignment.CENTER));
        }

        document.add(table);
    }

    // ==================== SINGLE LOT PDF COMPONENTS ====================

    private void addLotDetailCard(Document document, ParkingLot lot) {
        document.add(new Paragraph("Lot Information")
                .setFontSize(14)
                .setBold()
                .setFontColor(SECONDARY_COLOR)
                .setMarginBottom(10));

        // Detail card with 2 columns
        Table detailTable = new Table(UnitValue.createPercentArray(new float[]{50, 50}))
                .useAllAvailableWidth()
                .setBorder(new SolidBorder(BORDER_COLOR, 1))
                .setMarginBottom(20);

        // Left column
        Cell leftCol = new Cell().setBorder(Border.NO_BORDER).setPadding(16);
        addDetailRow(leftCol, "Lot Name", lot.getLotName());
        addDetailRow(leftCol, "Location", lot.getLocation());
        addDetailRow(leftCol, "Floor Level", lot.getFloorLevel());
        if (lot.getDescription() != null && !lot.getDescription().isEmpty()) {
            addDetailRow(leftCol, "Description", lot.getDescription());
        }
        detailTable.addCell(leftCol);

        // Right column
        Cell rightCol = new Cell().setBorder(Border.NO_BORDER).setPadding(16);
        addDetailRow(rightCol, "Total Slots", String.valueOf(lot.getTotalSlots()));
        addDetailRow(rightCol, "Available Slots", String.valueOf(lot.getAvailableSlots()));
        addDetailRow(rightCol, "Status", (Boolean.TRUE.equals(lot.getIsActive()) ? "Active" : "Inactive")
                + " - " + lot.getLotStatus().getDisplayName());
        addDetailRow(rightCol, "Created",
                lot.getCreatedAt() != null ? lot.getCreatedAt().format(DATE_FORMAT) : "N/A");
        addDetailRow(rightCol, "Last Updated",
                lot.getUpdatedAt() != null ? lot.getUpdatedAt().format(DATE_FORMAT) : "N/A");
        detailTable.addCell(rightCol);

        document.add(detailTable);

        // Occupancy bar visual
        addOccupancyBar(document, lot);
    }

    private void addOccupancyBar(Document document, ParkingLot lot) {
        int total = lot.getTotalSlots();
        int available = lot.getAvailableSlots();
        int occupied = total - available;
        double occupancyPct = total > 0 ? (double) occupied / total * 100 : 0;

        Table occTable = new Table(UnitValue.createPercentArray(new float[]{100}))
                .useAllAvailableWidth()
                .setMarginBottom(20);

        Cell occCell = new Cell()
                .setBorder(new SolidBorder(BORDER_COLOR, 1))
                .setPadding(16)
                .setBackgroundColor(WHITE);

        occCell.add(new Paragraph("Occupancy Overview")
                .setFontSize(11)
                .setBold()
                .setFontColor(SECONDARY_COLOR)
                .setMarginBottom(8));

        // Progress bar using a table
        float occWidth = (float) Math.max(occupancyPct, 2); // minimum 2% for visibility
        float freeWidth = Math.max(100 - occWidth, 2);

        Table barTable = new Table(UnitValue.createPercentArray(new float[]{occWidth, freeWidth}))
                .useAllAvailableWidth()
                .setMarginBottom(8);

        DeviceRgb barColor = occupancyPct < 50 ? SUCCESS_COLOR
                : occupancyPct < 80 ? WARNING_COLOR : DANGER_COLOR;

        Cell occupiedBar = new Cell().setBorder(Border.NO_BORDER)
                .setBackgroundColor(barColor)
                .setHeight(12);
        occupiedBar.add(new Paragraph("").setFontSize(1));
        barTable.addCell(occupiedBar);

        Cell freeBar = new Cell().setBorder(Border.NO_BORDER)
                .setBackgroundColor(BORDER_COLOR)
                .setHeight(12);
        freeBar.add(new Paragraph("").setFontSize(1));
        barTable.addCell(freeBar);

        occCell.add(barTable);

        // Legend
        Table legendTable = new Table(UnitValue.createPercentArray(new float[]{50, 50}))
                .useAllAvailableWidth();

        Cell leftLegend = new Cell().setBorder(Border.NO_BORDER);
        leftLegend.add(new Paragraph()
                .add(new Text("● ").setFontColor(barColor).setFontSize(10))
                .add(new Text("Occupied: " + occupied + " slots (" + String.format("%.1f", occupancyPct) + "%)")
                        .setFontSize(9).setFontColor(MUTED_TEXT)));
        legendTable.addCell(leftLegend);

        Cell rightLegend = new Cell().setBorder(Border.NO_BORDER)
                .setTextAlignment(TextAlignment.RIGHT);
        rightLegend.add(new Paragraph()
                .add(new Text("● ").setFontColor(BORDER_COLOR).setFontSize(10))
                .add(new Text("Available: " + available + " slots (" + String.format("%.1f", 100 - occupancyPct) + "%)")
                        .setFontSize(9).setFontColor(MUTED_TEXT)));
        legendTable.addCell(rightLegend);

        occCell.add(legendTable);
        occTable.addCell(occCell);
        document.add(occTable);
    }

    private void addSlotStatisticsSection(Document document, ParkingSlotService.SlotStatistics stats) {
        document.add(new Paragraph("Slot Statistics")
                .setFontSize(14)
                .setBold()
                .setFontColor(SECONDARY_COLOR)
                .setMarginBottom(10));

        Table statsTable = new Table(UnitValue.createPercentArray(new float[]{25, 25, 25, 25}))
                .useAllAvailableWidth()
                .setMarginBottom(8);

        statsTable.addCell(createStatCard("Total Slots", String.valueOf(stats.getTotalSlots()), PRIMARY_COLOR));
        statsTable.addCell(createStatCard("Available", String.valueOf(stats.getAvailableSlots()), SUCCESS_COLOR));
        statsTable.addCell(createStatCard("Occupied", String.valueOf(stats.getOccupiedSlots()), DANGER_COLOR));
        statsTable.addCell(createStatCard("Reserved", String.valueOf(stats.getReservedSlots()), WARNING_COLOR));

        document.add(statsTable);

        // Section breakdown
        Table sectionTable = new Table(UnitValue.createPercentArray(new float[]{33, 33, 34}))
                .useAllAvailableWidth()
                .setMarginBottom(20);

        sectionTable.addCell(createStatCard("VIP Slots", String.valueOf(stats.getVipSlots()),
                new DeviceRgb(111, 66, 193)));
        sectionTable.addCell(createStatCard("Block A Slots", String.valueOf(stats.getBlockASlots()), PRIMARY_COLOR));
        sectionTable.addCell(createStatCard("Block B Slots", String.valueOf(stats.getBlockBSlots()), SECONDARY_COLOR));

        document.add(sectionTable);
    }

    private void addSlotBreakdownTable(Document document, List<ParkingSlot> slots) {
        document.add(new Paragraph("Slot Details")
                .setFontSize(14)
                .setBold()
                .setFontColor(SECONDARY_COLOR)
                .setMarginBottom(10));

        // Limit to first 50 slots to avoid overly long PDFs
        int displayLimit = Math.min(slots.size(), 50);

        Table table = new Table(UnitValue.createPercentArray(new float[]{8, 20, 18, 18, 18, 18}))
                .useAllAvailableWidth()
                .setMarginBottom(10);

        String[] headers = {"#", "Slot Number", "Section", "Type", "Status", "Active"};
        for (String header : headers) {
            Cell headerCell = new Cell()
                    .setBackgroundColor(SECONDARY_COLOR)
                    .setPadding(8)
                    .setBorder(Border.NO_BORDER);
            headerCell.add(new Paragraph(header)
                    .setFontSize(9)
                    .setBold()
                    .setFontColor(WHITE)
                    .setTextAlignment(TextAlignment.CENTER));
            table.addHeaderCell(headerCell);
        }

        boolean alternate = false;
        for (int i = 0; i < displayLimit; i++) {
            ParkingSlot slot = slots.get(i);
            DeviceRgb rowBg = alternate ? LIGHT_BG : WHITE;
            alternate = !alternate;

            table.addCell(createDataCell(String.valueOf(i + 1), rowBg, TextAlignment.CENTER));
            table.addCell(createDataCell(slot.getSlotNumber(), rowBg, TextAlignment.CENTER));
            table.addCell(createDataCell(slot.getSlotSection().getDisplayName(), rowBg, TextAlignment.CENTER));
            table.addCell(createDataCell(slot.getSlotType().name(), rowBg, TextAlignment.CENTER));

            // Status with color
            Cell statusCell = new Cell()
                    .setBackgroundColor(rowBg)
                    .setPadding(6)
                    .setBorder(new SolidBorder(BORDER_COLOR, 0.5f))
                    .setTextAlignment(TextAlignment.CENTER);
            DeviceRgb slotStatusColor = getSlotStatusColor(slot.getSlotStatus());
            statusCell.add(new Paragraph(slot.getSlotStatus().name())
                    .setFontSize(8)
                    .setBold()
                    .setFontColor(slotStatusColor));
            table.addCell(statusCell);

            // Active
            String activeText = Boolean.TRUE.equals(slot.getIsActive()) ? "Yes" : "No";
            DeviceRgb activeColor = Boolean.TRUE.equals(slot.getIsActive()) ? SUCCESS_COLOR : DANGER_COLOR;
            Cell activeCell = new Cell()
                    .setBackgroundColor(rowBg)
                    .setPadding(6)
                    .setBorder(new SolidBorder(BORDER_COLOR, 0.5f))
                    .setTextAlignment(TextAlignment.CENTER);
            activeCell.add(new Paragraph(activeText)
                    .setFontSize(8)
                    .setBold()
                    .setFontColor(activeColor));
            table.addCell(activeCell);
        }

        document.add(table);

        if (slots.size() > displayLimit) {
            document.add(new Paragraph("... and " + (slots.size() - displayLimit) + " more slots (showing first " + displayLimit + ")")
                    .setFontSize(9)
                    .setFontColor(MUTED_TEXT)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginBottom(15));
        }
    }

    // ==================== SLOT PDF GENERATION ====================

    /**
     * Generate PDF report for ALL slots across all lots (with visual structure)
     */
    public byte[] generateAllSlotsPdf() {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            PdfWriter writer = new PdfWriter(baos);
            PdfDocument pdfDoc = new PdfDocument(writer);
            Document document = new Document(pdfDoc, PageSize.A4);
            document.setMargins(36, 36, 36, 36);

            List<ParkingLot> lots = parkingSlotService.getAvailableLotsForSlots();
            List<ParkingSlot> allSlots = parkingSlotService.getAllSlots();

            // Header
            addReportHeader(document, "All Parking Slots Report",
                    "Complete slot structure overview for all parking lots");

            // Overall summary
            addAllSlotsSummary(document, lots, allSlots);

            // Per-lot slot structure
            for (ParkingLot lot : lots) {
                List<ParkingSlot> lotSlots = allSlots.stream()
                        .filter(s -> s.getParkingLot().getId().equals(lot.getId()))
                        .collect(Collectors.toList());

                if (!lotSlots.isEmpty()) {
                    addLotSlotStructure(document, lot, lotSlots, pdfDoc);
                }
            }

            // Footer
            addReportFooter(document);

            document.close();
            return baos.toByteArray();

        } catch (Exception e) {
            throw new RuntimeException("Failed to generate All Slots PDF: " + e.getMessage(), e);
        }
    }

    /**
     * Generate PDF report for slots of a SINGLE lot (with visual structure)
     */
    public byte[] generateLotSlotsPdf(Long lotId) {
        try {
            ParkingLot lot = parkingLotService.getParkingLotById(lotId)
                    .orElseThrow(() -> new RuntimeException("Parking lot not found with ID: " + lotId));

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            PdfWriter writer = new PdfWriter(baos);
            PdfDocument pdfDoc = new PdfDocument(writer);
            Document document = new Document(pdfDoc, PageSize.A4);
            document.setMargins(36, 36, 36, 36);

            List<ParkingSlot> slots = parkingSlotService.getSlotsByLotId(lotId);
            ParkingSlotService.SlotStatistics stats = parkingSlotService.getSlotStatistics(lotId);

            // Header
            addReportHeader(document, lot.getLotName() + " - Slots Report",
                    "Detailed slot structure for " + lot.getLocation() + " - Floor " + lot.getFloorLevel());

            // Lot info bar
            addLotInfoBar(document, lot);

            // Statistics
            addSlotStatisticsSection(document, stats);

            // Visual slot structure
            if (!slots.isEmpty()) {
                addVisualSlotMap(document, lot, slots);

                // Detailed slot table
                addDetailedSlotTable(document, slots);
            } else {
                document.add(new Paragraph("No slots have been generated for this lot yet.")
                        .setFontSize(11)
                        .setFontColor(MUTED_TEXT)
                        .setTextAlignment(TextAlignment.CENTER)
                        .setMarginTop(20)
                        .setMarginBottom(20));
            }

            // Footer
            addReportFooter(document);

            document.close();
            return baos.toByteArray();

        } catch (Exception e) {
            throw new RuntimeException("Failed to generate Lot Slots PDF: " + e.getMessage(), e);
        }
    }

    // ==================== SLOT PDF COMPONENTS ====================

    private void addAllSlotsSummary(Document document, List<ParkingLot> lots, List<ParkingSlot> allSlots) {
        document.add(new Paragraph("Overall Summary")
                .setFontSize(14)
                .setBold()
                .setFontColor(SECONDARY_COLOR)
                .setMarginBottom(10));

        long totalSlots = allSlots.size();
        long available = allSlots.stream().filter(s -> s.getSlotStatus() == ParkingSlot.SlotStatus.AVAILABLE).count();
        long occupied = allSlots.stream().filter(s -> s.getSlotStatus() == ParkingSlot.SlotStatus.OCCUPIED).count();
        long reserved = allSlots.stream().filter(s -> s.getSlotStatus() == ParkingSlot.SlotStatus.RESERVED).count();
        long vipSlots = allSlots.stream().filter(s -> s.getSlotSection() == ParkingSlot.SlotSection.VIP).count();
        long activeLots = lots.size();

        Table summaryTable = new Table(UnitValue.createPercentArray(new float[]{16.6f, 16.6f, 16.6f, 16.6f, 16.6f, 17f}))
                .useAllAvailableWidth()
                .setMarginBottom(20);

        summaryTable.addCell(createStatCard("Total Slots", String.valueOf(totalSlots), PRIMARY_COLOR));
        summaryTable.addCell(createStatCard("Available", String.valueOf(available), SUCCESS_COLOR));
        summaryTable.addCell(createStatCard("Occupied", String.valueOf(occupied), DANGER_COLOR));
        summaryTable.addCell(createStatCard("Reserved", String.valueOf(reserved), WARNING_COLOR));
        summaryTable.addCell(createStatCard("VIP Slots", String.valueOf(vipSlots), VIP_COLOR));
        summaryTable.addCell(createStatCard("Active Lots", String.valueOf(activeLots), SECONDARY_COLOR));

        document.add(summaryTable);

        // Status legend
        addStatusLegend(document);
    }

    private void addStatusLegend(Document document) {
        Table legendTable = new Table(UnitValue.createPercentArray(new float[]{25, 25, 25, 25}))
                .useAllAvailableWidth()
                .setMarginBottom(15);

        legendTable.addCell(createLegendItem("Available", SUCCESS_COLOR));
        legendTable.addCell(createLegendItem("Occupied", DANGER_COLOR));
        legendTable.addCell(createLegendItem("Reserved", WARNING_COLOR));
        legendTable.addCell(createLegendItem("Maintenance", INFO_COLOR));

        document.add(legendTable);
    }

    private Cell createLegendItem(String label, DeviceRgb color) {
        Cell cell = new Cell().setBorder(Border.NO_BORDER).setPadding(4);
        Paragraph p = new Paragraph()
                .add(new Text("■ ").setFontColor(color).setFontSize(12))
                .add(new Text(label).setFontSize(8).setFontColor(MUTED_TEXT));
        cell.add(p);
        return cell;
    }

    private void addLotInfoBar(Document document, ParkingLot lot) {
        Table infoBar = new Table(UnitValue.createPercentArray(new float[]{100}))
                .useAllAvailableWidth()
                .setMarginBottom(15);

        Cell barCell = new Cell()
                .setBackgroundColor(LIGHT_BG)
                .setBorder(new SolidBorder(BORDER_COLOR, 1))
                .setPadding(12);

        Table innerTable = new Table(UnitValue.createPercentArray(new float[]{25, 25, 25, 25}))
                .useAllAvailableWidth();

        Cell c1 = new Cell().setBorder(Border.NO_BORDER);
        c1.add(new Paragraph().add(new Text("Location: ").setFontSize(8).setFontColor(MUTED_TEXT))
                .add(new Text(lot.getLocation()).setFontSize(9).setBold().setFontColor(DARK_TEXT)));
        innerTable.addCell(c1);

        Cell c2 = new Cell().setBorder(Border.NO_BORDER);
        c2.add(new Paragraph().add(new Text("Floor: ").setFontSize(8).setFontColor(MUTED_TEXT))
                .add(new Text(lot.getFloorLevel()).setFontSize(9).setBold().setFontColor(DARK_TEXT)));
        innerTable.addCell(c2);

        Cell c3 = new Cell().setBorder(Border.NO_BORDER);
        c3.add(new Paragraph().add(new Text("Capacity: ").setFontSize(8).setFontColor(MUTED_TEXT))
                .add(new Text(String.valueOf(lot.getTotalSlots()) + " slots").setFontSize(9).setBold().setFontColor(DARK_TEXT)));
        innerTable.addCell(c3);

        Cell c4 = new Cell().setBorder(Border.NO_BORDER);
        String statusStr = Boolean.TRUE.equals(lot.getIsActive()) ? "Active" : "Inactive";
        DeviceRgb statusColor = Boolean.TRUE.equals(lot.getIsActive()) ? SUCCESS_COLOR : MUTED_TEXT;
        c4.add(new Paragraph().add(new Text("Status: ").setFontSize(8).setFontColor(MUTED_TEXT))
                .add(new Text(statusStr).setFontSize(9).setBold().setFontColor(statusColor)));
        innerTable.addCell(c4);

        barCell.add(innerTable);
        infoBar.addCell(barCell);
        document.add(infoBar);
    }

    private void addLotSlotStructure(Document document, ParkingLot lot, List<ParkingSlot> lotSlots, PdfDocument pdfDoc) {
        // Lot title bar
        Table lotHeader = new Table(UnitValue.createPercentArray(new float[]{100}))
                .useAllAvailableWidth()
                .setMarginTop(15)
                .setMarginBottom(10);

        Cell headerCell = new Cell()
                .setBackgroundColor(SECONDARY_COLOR)
                .setPadding(10)
                .setBorder(Border.NO_BORDER);

        Table headerInner = new Table(UnitValue.createPercentArray(new float[]{60, 40}))
                .useAllAvailableWidth();

        Cell nameCell = new Cell().setBorder(Border.NO_BORDER);
        nameCell.add(new Paragraph(lot.getLotName())
                .setFontSize(13).setBold().setFontColor(WHITE));
        nameCell.add(new Paragraph(lot.getLocation() + " - Floor " + lot.getFloorLevel())
                .setFontSize(8).setFontColor(new DeviceRgb(200, 200, 200)));
        headerInner.addCell(nameCell);

        Cell countCell = new Cell().setBorder(Border.NO_BORDER)
                .setTextAlignment(TextAlignment.RIGHT)
                .setVerticalAlignment(VerticalAlignment.MIDDLE);
        countCell.add(new Paragraph(lotSlots.size() + " slots")
                .setFontSize(11).setBold().setFontColor(WHITE));
        headerInner.addCell(countCell);

        headerCell.add(headerInner);
        lotHeader.addCell(headerCell);
        document.add(lotHeader);

        // Visual slot map
        addVisualSlotMap(document, lot, lotSlots);
    }

    private void addVisualSlotMap(Document document, ParkingLot lot, List<ParkingSlot> slots) {
        // Group slots by section
        Map<ParkingSlot.SlotSection, List<ParkingSlot>> sectionMap = slots.stream()
                .collect(Collectors.groupingBy(ParkingSlot::getSlotSection,
                        LinkedHashMap::new, Collectors.toList()));

        // Container
        Table mapContainer = new Table(UnitValue.createPercentArray(new float[]{100}))
                .useAllAvailableWidth()
                .setMarginBottom(15);

        Cell mapCell = new Cell()
                .setBorder(new SolidBorder(BORDER_COLOR, 1))
                .setPadding(15)
                .setBackgroundColor(WHITE);

        mapCell.add(new Paragraph("Parking Layout Structure")
                .setFontSize(12).setBold().setFontColor(SECONDARY_COLOR).setMarginBottom(12));

        // VIP Section (top, full width)
        List<ParkingSlot> vipSlots = sectionMap.getOrDefault(ParkingSlot.SlotSection.VIP, new ArrayList<>());
        if (!vipSlots.isEmpty()) {
            mapCell.add(buildSectionVisual("VIP SECTION", vipSlots, VIP_COLOR,
                    new DeviceRgb(255, 248, 225)));
        }

        // Entrance / Exit row
        Table entranceRow = new Table(UnitValue.createPercentArray(new float[]{50, 50}))
                .useAllAvailableWidth()
                .setMarginTop(8)
                .setMarginBottom(8);

        Cell entranceCell = new Cell().setBorder(Border.NO_BORDER).setPadding(4);
        entranceCell.add(new Paragraph("▼ ENTRANCE")
                .setFontSize(8).setBold().setFontColor(PRIMARY_COLOR)
                .setTextAlignment(TextAlignment.LEFT));
        entranceRow.addCell(entranceCell);

        Cell exitCell = new Cell().setBorder(Border.NO_BORDER).setPadding(4)
                .setTextAlignment(TextAlignment.RIGHT);
        exitCell.add(new Paragraph("EXIT ▲")
                .setFontSize(8).setBold().setFontColor(PRIMARY_COLOR)
                .setTextAlignment(TextAlignment.RIGHT));
        entranceRow.addCell(exitCell);

        mapCell.add(entranceRow);

        // Block B (left) and Block A (right) side by side
        List<ParkingSlot> blockBSlots = sectionMap.getOrDefault(ParkingSlot.SlotSection.BLOCK_B, new ArrayList<>());
        List<ParkingSlot> blockASlots = sectionMap.getOrDefault(ParkingSlot.SlotSection.BLOCK_A, new ArrayList<>());

        if (!blockBSlots.isEmpty() || !blockASlots.isEmpty()) {
            Table blocksRow = new Table(UnitValue.createPercentArray(new float[]{50, 50}))
                    .useAllAvailableWidth();

            // Block B
            Cell blockBCell = new Cell().setBorder(Border.NO_BORDER).setPaddingRight(5);
            if (!blockBSlots.isEmpty()) {
                blockBCell.add(buildSectionVisual("BLOCK B", blockBSlots, BLOCK_B_COLOR,
                        new DeviceRgb(230, 242, 255)));
            } else {
                blockBCell.add(new Paragraph("No Block B slots")
                        .setFontSize(8).setFontColor(MUTED_TEXT).setTextAlignment(TextAlignment.CENTER));
            }
            blocksRow.addCell(blockBCell);

            // Block A
            Cell blockACell = new Cell().setBorder(Border.NO_BORDER).setPaddingLeft(5);
            if (!blockASlots.isEmpty()) {
                blockACell.add(buildSectionVisual("BLOCK A", blockASlots, BLOCK_A_COLOR,
                        new DeviceRgb(230, 255, 237)));
            } else {
                blockACell.add(new Paragraph("No Block A slots")
                        .setFontSize(8).setFontColor(MUTED_TEXT).setTextAlignment(TextAlignment.CENTER));
            }
            blocksRow.addCell(blockACell);

            mapCell.add(blocksRow);
        }

        // Section summary
        mapCell.add(buildSectionSummaryBar(sectionMap));

        mapContainer.addCell(mapCell);
        document.add(mapContainer);
    }

    private Div buildSectionVisual(String sectionName, List<ParkingSlot> slots,
                                    DeviceRgb accentColor, DeviceRgb bgColor) {
        Div sectionDiv = new Div()
                .setBackgroundColor(bgColor)
                .setBorder(new SolidBorder(accentColor, 1.5f))
                .setPadding(10)
                .setMarginBottom(5);

        // Section header
        long availCount = slots.stream().filter(s -> s.getSlotStatus() == ParkingSlot.SlotStatus.AVAILABLE).count();
        long occupiedCount = slots.stream().filter(s -> s.getSlotStatus() == ParkingSlot.SlotStatus.OCCUPIED).count();
        long reservedCount = slots.stream().filter(s -> s.getSlotStatus() == ParkingSlot.SlotStatus.RESERVED).count();

        Table sectionHeader = new Table(UnitValue.createPercentArray(new float[]{40, 60}))
                .useAllAvailableWidth()
                .setMarginBottom(8);

        Cell nameC = new Cell().setBorder(Border.NO_BORDER);
        nameC.add(new Paragraph(sectionName)
                .setFontSize(9).setBold().setFontColor(accentColor));
        nameC.add(new Paragraph(slots.size() + " slots")
                .setFontSize(7).setFontColor(MUTED_TEXT));
        sectionHeader.addCell(nameC);

        Cell badgesC = new Cell().setBorder(Border.NO_BORDER)
                .setTextAlignment(TextAlignment.RIGHT)
                .setVerticalAlignment(VerticalAlignment.MIDDLE);
        Paragraph badges = new Paragraph().setFontSize(7);
        badges.add(new Text(availCount + " Avail ").setFontColor(SUCCESS_COLOR).setBold());
        badges.add(new Text(occupiedCount + " Occ ").setFontColor(DANGER_COLOR).setBold());
        badges.add(new Text(reservedCount + " Rsv").setFontColor(WARNING_COLOR).setBold());
        badgesC.add(badges);
        sectionHeader.addCell(badgesC);

        sectionDiv.add(sectionHeader);

        // Slot grid - group by row
        Map<Integer, List<ParkingSlot>> rowMap = slots.stream()
                .collect(Collectors.groupingBy(
                        s -> s.getRowNumber() != null ? s.getRowNumber() : 1,
                        LinkedHashMap::new, Collectors.toList()));

        // Calculate columns per row for grid sizing
        int maxCols = rowMap.values().stream()
                .mapToInt(List::size)
                .max().orElse(10);
        // Cap columns to keep slots readable
        int gridCols = Math.min(maxCols, 15);

        for (Map.Entry<Integer, List<ParkingSlot>> rowEntry : rowMap.entrySet()) {
            List<ParkingSlot> rowSlots = rowEntry.getValue();
            rowSlots.sort(Comparator.comparingInt(s -> s.getColumnNumber() != null ? s.getColumnNumber() : 0));

            // Build a row: label + slot cells
            float[] colWidths = new float[gridCols + 1];
            colWidths[0] = 6; // row label
            for (int i = 1; i <= gridCols; i++) colWidths[i] = (94f / gridCols);

            Table rowTable = new Table(UnitValue.createPercentArray(colWidths))
                    .useAllAvailableWidth()
                    .setMarginBottom(2);

            // Row label
            Cell labelC = new Cell().setBorder(Border.NO_BORDER)
                    .setVerticalAlignment(VerticalAlignment.MIDDLE);
            labelC.add(new Paragraph("R" + rowEntry.getKey())
                    .setFontSize(6).setBold().setFontColor(MUTED_TEXT));
            rowTable.addCell(labelC);

            // Slot cells
            for (int i = 0; i < gridCols; i++) {
                if (i < rowSlots.size()) {
                    ParkingSlot slot = rowSlots.get(i);
                    DeviceRgb slotBg = getSlotCellBgColor(slot.getSlotStatus());
                    DeviceRgb slotBorder = getSlotStatusColor(slot.getSlotStatus());

                    Cell slotCell = new Cell()
                            .setBackgroundColor(slotBg)
                            .setBorder(new SolidBorder(slotBorder, 1))
                            .setPadding(2)
                            .setTextAlignment(TextAlignment.CENTER)
                            .setVerticalAlignment(VerticalAlignment.MIDDLE)
                            .setHeight(18);

                    String displayNum = slot.getSlotNumber();
                    // Show just the short part after the last dash
                    int dashIdx = displayNum.lastIndexOf('-');
                    if (dashIdx >= 0 && dashIdx < displayNum.length() - 1) {
                        displayNum = displayNum.substring(dashIdx + 1);
                    }

                    slotCell.add(new Paragraph(displayNum)
                            .setFontSize(5.5f).setBold().setFontColor(slotBorder)
                            .setTextAlignment(TextAlignment.CENTER));
                    rowTable.addCell(slotCell);
                } else {
                    // Empty cell
                    Cell emptyCell = new Cell().setBorder(Border.NO_BORDER)
                            .setHeight(18);
                    emptyCell.add(new Paragraph("").setFontSize(1));
                    rowTable.addCell(emptyCell);
                }
            }

            sectionDiv.add(rowTable);
        }

        return sectionDiv;
    }

    private Table buildSectionSummaryBar(Map<ParkingSlot.SlotSection, List<ParkingSlot>> sectionMap) {
        Table summaryBar = new Table(UnitValue.createPercentArray(new float[]{33, 33, 34}))
                .useAllAvailableWidth()
                .setMarginTop(10);

        for (ParkingSlot.SlotSection section : ParkingSlot.SlotSection.values()) {
            List<ParkingSlot> sectionSlots = sectionMap.getOrDefault(section, new ArrayList<>());
            DeviceRgb color = getSectionColor(section);

            Cell c = new Cell()
                    .setBorder(Border.NO_BORDER)
                    .setPadding(6)
                    .setTextAlignment(TextAlignment.CENTER);

            c.add(new Paragraph(section.getDisplayName())
                    .setFontSize(8).setBold().setFontColor(color));
            c.add(new Paragraph(sectionSlots.size() + " slots")
                    .setFontSize(7).setFontColor(MUTED_TEXT));

            summaryBar.addCell(c);
        }

        return summaryBar;
    }

    private void addDetailedSlotTable(Document document, List<ParkingSlot> slots) {
        document.add(new Paragraph("Detailed Slot List")
                .setFontSize(14)
                .setBold()
                .setFontColor(SECONDARY_COLOR)
                .setMarginTop(10)
                .setMarginBottom(10));

        Table table = new Table(UnitValue.createPercentArray(new float[]{6, 16, 14, 14, 14, 12, 12, 12}))
                .useAllAvailableWidth()
                .setMarginBottom(15);

        String[] headers = {"#", "Slot No.", "Section", "Type", "Status", "Row", "Col", "Active"};
        for (String header : headers) {
            Cell headerCell = new Cell()
                    .setBackgroundColor(SECONDARY_COLOR)
                    .setPadding(7)
                    .setBorder(Border.NO_BORDER);
            headerCell.add(new Paragraph(header)
                    .setFontSize(8).setBold().setFontColor(WHITE)
                    .setTextAlignment(TextAlignment.CENTER));
            table.addHeaderCell(headerCell);
        }

        // Show all slots (max 100)
        int displayLimit = Math.min(slots.size(), 100);
        boolean alternate = false;

        for (int i = 0; i < displayLimit; i++) {
            ParkingSlot slot = slots.get(i);
            DeviceRgb rowBg = alternate ? LIGHT_BG : WHITE;
            alternate = !alternate;

            table.addCell(createDataCell(String.valueOf(i + 1), rowBg, TextAlignment.CENTER));
            table.addCell(createDataCell(slot.getSlotNumber(), rowBg, TextAlignment.CENTER));

            // Section with color
            Cell sectionCell = new Cell()
                    .setBackgroundColor(rowBg)
                    .setPadding(6)
                    .setBorder(new SolidBorder(BORDER_COLOR, 0.5f))
                    .setTextAlignment(TextAlignment.CENTER);
            sectionCell.add(new Paragraph(slot.getSlotSection().getDisplayName())
                    .setFontSize(8).setBold().setFontColor(getSectionColor(slot.getSlotSection())));
            table.addCell(sectionCell);

            table.addCell(createDataCell(slot.getSlotType().getDisplayName(), rowBg, TextAlignment.CENTER));

            // Status with color
            Cell statusCell = new Cell()
                    .setBackgroundColor(rowBg)
                    .setPadding(6)
                    .setBorder(new SolidBorder(BORDER_COLOR, 0.5f))
                    .setTextAlignment(TextAlignment.CENTER);
            statusCell.add(new Paragraph(slot.getSlotStatus().getDisplayName())
                    .setFontSize(8).setBold().setFontColor(getSlotStatusColor(slot.getSlotStatus())));
            table.addCell(statusCell);

            // Row number
            String rowNum = slot.getRowNumber() != null ? String.valueOf(slot.getRowNumber()) : "-";
            table.addCell(createDataCell(rowNum, rowBg, TextAlignment.CENTER));

            // Column number
            String colNum = slot.getColumnNumber() != null ? String.valueOf(slot.getColumnNumber()) : "-";
            table.addCell(createDataCell(colNum, rowBg, TextAlignment.CENTER));

            // Active
            Cell activeCell = new Cell()
                    .setBackgroundColor(rowBg)
                    .setPadding(6)
                    .setBorder(new SolidBorder(BORDER_COLOR, 0.5f))
                    .setTextAlignment(TextAlignment.CENTER);
            boolean active = Boolean.TRUE.equals(slot.getIsActive());
            activeCell.add(new Paragraph(active ? "Yes" : "No")
                    .setFontSize(8).setBold().setFontColor(active ? SUCCESS_COLOR : DANGER_COLOR));
            table.addCell(activeCell);
        }

        document.add(table);

        if (slots.size() > displayLimit) {
            document.add(new Paragraph("... and " + (slots.size() - displayLimit) + " more slots (showing first " + displayLimit + ")")
                    .setFontSize(9)
                    .setFontColor(MUTED_TEXT)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginBottom(10));
        }
    }

    // ==================== UTILITY METHODS ====================

    private void addDetailRow(Cell container, String label, String value) {
        Paragraph row = new Paragraph()
                .setMarginBottom(6);
        row.add(new Text(label + ": ")
                .setFontSize(9)
                .setFontColor(MUTED_TEXT));
        row.add(new Text(value)
                .setFontSize(10)
                .setBold()
                .setFontColor(DARK_TEXT));
        container.add(row);
    }

    private Cell createDataCell(String text, DeviceRgb bgColor, TextAlignment alignment) {
        Cell cell = new Cell()
                .setBackgroundColor(bgColor)
                .setPadding(8)
                .setBorder(new SolidBorder(BORDER_COLOR, 0.5f))
                .setTextAlignment(alignment)
                .setVerticalAlignment(VerticalAlignment.MIDDLE);
        cell.add(new Paragraph(text)
                .setFontSize(9)
                .setFontColor(DARK_TEXT));
        return cell;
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

    private DeviceRgb getStatusColor(ParkingLot lot) {
        if (!Boolean.TRUE.equals(lot.getIsActive())) {
            return MUTED_TEXT;
        }
        return switch (lot.getLotStatus()) {
            case AVAILABLE -> SUCCESS_COLOR;
            case UNDER_MAINTENANCE -> WARNING_COLOR;
            case TEMPORARILY_UNAVAILABLE -> DANGER_COLOR;
        };
    }

    private DeviceRgb getSlotStatusColor(ParkingSlot.SlotStatus status) {
        return switch (status) {
            case AVAILABLE -> SUCCESS_COLOR;
            case OCCUPIED -> DANGER_COLOR;
            case RESERVED -> WARNING_COLOR;
            case BLOCKED -> new DeviceRgb(108, 117, 125);
            case MAINTENANCE -> INFO_COLOR;
            case OUT_OF_ORDER -> DANGER_COLOR;
        };
    }

    private DeviceRgb getSlotCellBgColor(ParkingSlot.SlotStatus status) {
        return switch (status) {
            case AVAILABLE -> new DeviceRgb(230, 255, 237);
            case OCCUPIED -> new DeviceRgb(255, 230, 230);
            case RESERVED -> new DeviceRgb(255, 248, 225);
            case BLOCKED -> new DeviceRgb(240, 240, 240);
            case MAINTENANCE -> new DeviceRgb(225, 245, 250);
            case OUT_OF_ORDER -> new DeviceRgb(255, 230, 230);
        };
    }

    private DeviceRgb getSectionColor(ParkingSlot.SlotSection section) {
        return switch (section) {
            case VIP -> VIP_COLOR;
            case BLOCK_A -> BLOCK_A_COLOR;
            case BLOCK_B -> BLOCK_B_COLOR;
        };
    }
}
