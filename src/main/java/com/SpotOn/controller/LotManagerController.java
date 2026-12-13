package com.SpotOn.controller;

import com.SpotOn.model.ParkingLot;
import com.SpotOn.model.ParkingSlot;
import com.SpotOn.model.ParkingSlot.SlotSection;
import com.SpotOn.service.ParkingLotPdfService;
import com.SpotOn.service.ParkingLotService;
import com.SpotOn.service.ParkingSlotService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Controller
@RequestMapping("/admin/lot-manager")
public class LotManagerController {

    @Autowired
    private ParkingLotService parkingLotService;

    @Autowired
    private ParkingSlotService parkingSlotService;

    @Autowired
    private ParkingLotPdfService parkingLotPdfService;

    // Check if user is lot manager
    private boolean isLotManager(HttpSession session) {
        Boolean isAdmin = (Boolean) session.getAttribute("isAdmin");
        String role = (String) session.getAttribute("adminRole");
        return isAdmin != null && isAdmin && "LOT_MANAGER".equals(role);
    }

    @GetMapping("/lots")
    public String viewAllLots(HttpSession session, Model model) {
        if (!isLotManager(session)) {
            return "redirect:/admin/login";
        }

        model.addAttribute("lots", parkingLotService.getAllParkingLots());
        return "admin/lot-manager/lots";
    }

    @GetMapping("/create")
    public String showCreateLotForm(HttpSession session, Model model) {
        if (!isLotManager(session)) {
            return "redirect:/admin/login";
        }

        model.addAttribute("parkingLot", new ParkingLot());
        return "admin/lot-manager/create-lot";
    }

    @PostMapping("/create")
    public String createLot(@Valid @ModelAttribute ParkingLot parkingLot,
            BindingResult bindingResult,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (!isLotManager(session)) {
            return "redirect:/admin/login";
        }

        if (bindingResult.hasErrors()) {
            model.addAttribute("parkingLot", parkingLot);
            return "admin/lot-manager/create-lot";
        }

        try {
            // Simulate processing time for loading indicator
            Thread.sleep(1000);

            // Set available slots equal to total slots initially
            parkingLot.setAvailableSlots(parkingLot.getTotalSlots());
            parkingLotService.createParkingLot(parkingLot);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Parking lot '" + parkingLot.getLotName() + "' created successfully!");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/admin/lot-manager/create";
        }

        return "redirect:/admin/lot-manager/lots";
    }

    @GetMapping("/edit/{id}")
    public String showEditLotForm(@PathVariable Long id,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (!isLotManager(session)) {
            return "redirect:/admin/login";
        }

        Optional<ParkingLot> parkingLotOpt = parkingLotService.getParkingLotById(id);
        if (parkingLotOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Parking lot not found!");
            return "redirect:/admin/lot-manager/lots";
        }

        model.addAttribute("parkingLot", parkingLotOpt.get());
        return "admin/lot-manager/edit-lot";
    }

    @PostMapping("/update/{id}")
    public String updateLot(@PathVariable Long id,
            @Valid @ModelAttribute ParkingLot parkingLot,
            BindingResult bindingResult,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (!isLotManager(session)) {
            return "redirect:/admin/login";
        }

        if (bindingResult.hasErrors()) {
            model.addAttribute("parkingLot", parkingLot);
            return "admin/lot-manager/edit-lot";
        }

        try {
            // Simulate processing time for loading indicator
            Thread.sleep(800);

            parkingLotService.updateParkingLot(id, parkingLot);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Parking lot '" + parkingLot.getLotName() + "' updated successfully!");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/admin/lot-manager/edit/" + id;
        }

        return "redirect:/admin/lot-manager/lots";
    }

    @PostMapping("/delete/{id}")
    public String deleteLot(@PathVariable Long id,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        if (!isLotManager(session)) {
            return "redirect:/admin/login";
        }

        try {
            // Simulate processing time for loading indicator
            Thread.sleep(1200);

            // Get the lot details before deletion for the success message
            Optional<ParkingLot> lotOpt = parkingLotService.getParkingLotById(id);
            String lotName = lotOpt.map(ParkingLot::getLotName).orElse("Unknown");

            // This now handles cascading deletion properly
            parkingLotService.deleteParkingLot(id);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Parking lot '" + lotName + "' and all related data have been permanently deleted!");

            System.out.println("DELETE SUCCESS: Lot ID " + id + " (" + lotName + ") permanently deleted by lot manager");

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            redirectAttributes.addFlashAttribute("errorMessage", "Operation was interrupted");
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            System.err.println("DELETE ERROR - Data Integrity: " + e.getMessage());
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Cannot delete this parking lot because it has existing reservations or related data. " +
                    "Please ensure all reservations are completed or cancelled before deletion.");
        } catch (RuntimeException e) {
            System.err.println("DELETE ERROR: " + e.getMessage());
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Failed to delete parking lot: " + e.getMessage());
        } catch (Exception e) {
            System.err.println("UNEXPECTED DELETE ERROR: " + e.getMessage());
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("errorMessage",
                    "An unexpected error occurred while deleting the parking lot.");
        }

        return "redirect:/admin/lot-manager/lots";
    }

    @GetMapping("/view/{id}")
    public String viewLot(@PathVariable Long id,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (!isLotManager(session)) {
            return "redirect:/admin/login";
        }

        Optional<ParkingLot> parkingLotOpt = parkingLotService.getParkingLotById(id);
        if (parkingLotOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Parking lot not found!");
            return "redirect:/admin/lot-manager/lots";
        }

        model.addAttribute("parkingLot", parkingLotOpt.get());
        return "admin/lot-manager/view-lot";
    }

    @GetMapping("")
    public String showDashboard(HttpSession session, Model model) {
        if (!isLotManager(session)) {
            return "redirect:/admin/login";
        }

        // Add dashboard statistics
        model.addAttribute("totalLots", parkingLotService.getAllParkingLots().size());
        model.addAttribute("totalCapacity", parkingLotService.getTotalCapacity());  // Now returns Long
        model.addAttribute("recentLots", parkingLotService.getAllParkingLots().stream().limit(5).toList());

        return "admin/lot-manager/dashboard";
    }

    // ==================== PDF DOWNLOAD ENDPOINTS ====================

    @GetMapping("/lots/pdf")
    public ResponseEntity<byte[]> downloadAllLotsPdf(HttpSession session) {
        if (!isLotManager(session)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        try {
            byte[] pdfBytes = parkingLotPdfService.generateAllLotsPdf();

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "SpotOn_All_Lots_Report.pdf");
            headers.setContentLength(pdfBytes.length);

            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("PDF Generation Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/lot/{id}/pdf")
    public ResponseEntity<byte[]> downloadSingleLotPdf(@PathVariable Long id, HttpSession session) {
        if (!isLotManager(session)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        try {
            byte[] pdfBytes = parkingLotPdfService.generateSingleLotPdf(id);

            Optional<ParkingLot> lotOpt = parkingLotService.getParkingLotById(id);
            String filename = lotOpt.map(lot -> "SpotOn_" + lot.getLotName().replaceAll("[^a-zA-Z0-9]", "_") + "_Report.pdf")
                    .orElse("SpotOn_Lot_Report.pdf");

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", filename);
            headers.setContentLength(pdfBytes.length);

            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("PDF Generation Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    // ==================== SLOT PDF DOWNLOAD ENDPOINTS ====================

    @GetMapping("/slots/pdf")
    public ResponseEntity<byte[]> downloadAllSlotsPdf(HttpSession session) {
        if (!isLotManager(session)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        try {
            byte[] pdfBytes = parkingLotPdfService.generateAllSlotsPdf();

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "SpotOn_All_Slots_Report.pdf");
            headers.setContentLength(pdfBytes.length);

            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("Slots PDF Generation Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/lot/{lotId}/slots/pdf")
    public ResponseEntity<byte[]> downloadLotSlotsPdf(@PathVariable Long lotId, HttpSession session) {
        if (!isLotManager(session)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        try {
            byte[] pdfBytes = parkingLotPdfService.generateLotSlotsPdf(lotId);

            Optional<ParkingLot> lotOpt = parkingLotService.getParkingLotById(lotId);
            String filename = lotOpt.map(lot -> "SpotOn_" + lot.getLotName().replaceAll("[^a-zA-Z0-9]", "_") + "_Slots_Report.pdf")
                    .orElse("SpotOn_Lot_Slots_Report.pdf");

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", filename);
            headers.setContentLength(pdfBytes.length);

            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("Lot Slots PDF Generation Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    // ==================== SLOT MANAGEMENT ENDPOINTS ====================

    @GetMapping("/slots")
    public String viewAllSlots(HttpSession session, Model model) {
        if (!isLotManager(session)) {
            return "redirect:/admin/login";
        }

        List<ParkingLot> lots = parkingSlotService.getAvailableLotsForSlots();
        List<ParkingSlot> allSlots = parkingSlotService.getAllSlots();

        // Calculate overall statistics
        long totalSlots = allSlots.size();
        long availableSlots = allSlots.stream().mapToLong(slot
                -> slot.getSlotStatus() == ParkingSlot.SlotStatus.AVAILABLE ? 1 : 0).sum();
        long occupiedSlots = allSlots.stream().mapToLong(slot
                -> slot.getSlotStatus() == ParkingSlot.SlotStatus.OCCUPIED ? 1 : 0).sum();
        long reservedSlots = allSlots.stream().mapToLong(slot
                -> slot.getSlotStatus() == ParkingSlot.SlotStatus.RESERVED ? 1 : 0).sum();
        long vipSlotsCount = allSlots.stream().mapToLong(slot
                -> slot.getSlotSection() == ParkingSlot.SlotSection.VIP ? 1 : 0).sum();

        model.addAttribute("lots", lots);
        model.addAttribute("slots", allSlots);
        model.addAttribute("totalSlots", totalSlots);
        model.addAttribute("availableSlots", availableSlots);
        model.addAttribute("occupiedSlots", occupiedSlots);
        model.addAttribute("reservedSlots", reservedSlots);
        model.addAttribute("vipSlotsCount", vipSlotsCount);
        model.addAttribute("totalLots", lots.size());

        return "admin/lot-manager/slots";
    }

    @GetMapping("/slots-lots")
    public String viewAvailableLots(HttpSession session, Model model) {
        if (!isLotManager(session)) {
            return "redirect:/admin/login";
        }

        List<ParkingLot> lots = parkingSlotService.getAvailableLotsForSlots();

        // Create a map to store real available slot counts for each lot
        Map<Long, Long> realAvailableSlots = new HashMap<>();
        for (ParkingLot lot : lots) {
            ParkingSlotService.SlotStatistics stats = parkingSlotService.getSlotStatistics(lot.getId());
            realAvailableSlots.put(lot.getId(), stats.getAvailableSlots());
        }

        model.addAttribute("lots", lots);
        model.addAttribute("realAvailableSlots", realAvailableSlots);
        return "admin/lot-manager/slots-lots";
    }

    @GetMapping("/lot/{lotId}/slots")
    public String viewLotSlots(@PathVariable Long lotId, HttpSession session, Model model,
            RedirectAttributes redirectAttributes) {
        if (!isLotManager(session)) {
            return "redirect:/admin/login";
        }

        Optional<ParkingLot> lotOpt = parkingLotService.getParkingLotById(lotId);
        if (lotOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Parking lot not found!");
            return "redirect:/admin/lot-manager/slots-lots";
        }

        model.addAttribute("lot", lotOpt.get());
        model.addAttribute("slots", parkingSlotService.getSlotsByLotId(lotId));
        model.addAttribute("statistics", parkingSlotService.getSlotStatistics(lotId));

        return "admin/lot-manager/view-lot-slots";
    }

    @GetMapping("/lot/{lotId}/generate")
    public String showGenerateForm(@PathVariable Long lotId, HttpSession session, Model model,
            RedirectAttributes redirectAttributes) {
        if (!isLotManager(session)) {
            return "redirect:/admin/login";
        }

        try {
            Optional<ParkingLot> lotOpt = parkingLotService.getParkingLotById(lotId);
            if (lotOpt.isEmpty()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Parking lot not found!");
                return "redirect:/admin/lot-manager/slots-lots";
            }

            ParkingLot lot = lotOpt.get();

            // Get capacity info
            ParkingSlotService.SlotCapacityInfo capacityInfo = parkingSlotService.getSlotCapacityInfo(lotId);

            // Add all required attributes
            model.addAttribute("lot", lot);
            model.addAttribute("sections", SlotSection.values());
            model.addAttribute("capacityInfo", capacityInfo);
            model.addAttribute("existingSlots", parkingSlotService.getSlotsByLotId(lotId));

            return "admin/lot-manager/generate-slots";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error loading page: " + e.getMessage());
            return "redirect:/admin/lot-manager/slots-lots";
        }
    }

    @PostMapping("/lot/{lotId}/generate")
    public String generateSlots(@PathVariable Long lotId,
            @RequestParam SlotSection section,
            @RequestParam int numberOfSlots,
            @RequestParam(defaultValue = "10") int slotsPerRow,
            @RequestParam(required = false, defaultValue = "false") boolean replace,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        if (!isLotManager(session)) {
            return "redirect:/admin/login";
        }

        try {
            List<ParkingSlot> generatedSlots;

            if (replace) {
                generatedSlots = parkingSlotService.replaceSlotSection(lotId, section, numberOfSlots, slotsPerRow);
                redirectAttributes.addFlashAttribute("successMessage",
                        "Successfully replaced " + section.getDisplayName() + " with " + generatedSlots.size() + " new slots");
            } else {
                generatedSlots = parkingSlotService.generateSlotsForSection(lotId, section, numberOfSlots, slotsPerRow);
                redirectAttributes.addFlashAttribute("successMessage",
                        "Successfully generated " + generatedSlots.size() + " slots for " + section.getDisplayName());
            }

        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/admin/lot-manager/lot/" + lotId + "/generate";
        }

        return "redirect:/admin/lot-manager/lot/" + lotId + "/slots";
    }

    @PostMapping("/slot/{slotId}/delete")
    public String deleteSlot(@PathVariable Long slotId, HttpSession session,
            RedirectAttributes redirectAttributes) {
        if (!isLotManager(session)) {
            return "redirect:/admin/login";
        }

        try {
            Optional<ParkingSlot> slotOpt = parkingSlotService.getSlotById(slotId);
            if (slotOpt.isEmpty()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Slot not found!");
                return "redirect:/admin/lot-manager/slots-lots";
            }

            Long lotId = slotOpt.get().getParkingLot().getId();
            String slotNumber = slotOpt.get().getSlotNumber();

            parkingSlotService.deleteSlot(slotId);

            redirectAttributes.addFlashAttribute("successMessage",
                    "Successfully deleted slot: " + slotNumber);

            return "redirect:/admin/lot-manager/lot/" + lotId + "/slots";

        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Cannot delete this slot because it has existing reservations in the system. " +
                    "The slot may have historical reservation data that must be preserved. " +
                    "Please contact system administrator if this slot needs to be decommissioned.");
            return "redirect:/admin/lot-manager/slots-lots";
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/admin/lot-manager/slots-lots";
        }
    }

    @PostMapping("/lot/{lotId}/section/{section}/delete")
    public String deleteSectionSlots(@PathVariable Long lotId, @PathVariable SlotSection section,
            HttpSession session, RedirectAttributes redirectAttributes) {
        if (!isLotManager(session)) {
            return "redirect:/admin/login";
        }

        try {
            parkingSlotService.deleteSectionSlots(lotId, section);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Successfully deleted all slots in " + section.getDisplayName() + " section");
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Cannot delete " + section.getDisplayName() + " section because some slots have existing reservations. " +
                    "Please ensure all slots in this section have no historical reservation data before deletion.");
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }

        return "redirect:/admin/lot-manager/lot/" + lotId + "/slots";
    }
}
