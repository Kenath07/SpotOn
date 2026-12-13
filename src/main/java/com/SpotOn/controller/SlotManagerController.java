package com.SpotOn.controller;

import com.SpotOn.model.ParkingLot;
import com.SpotOn.model.ParkingSlot;
import com.SpotOn.model.ParkingSlot.SlotSection;
import com.SpotOn.service.ParkingLotService;
import com.SpotOn.service.ParkingSlotService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Controller
@RequestMapping("/admin/slot-manager")
public class SlotManagerController {

    @Autowired
    private ParkingSlotService parkingSlotService;

    @Autowired
    private ParkingLotService parkingLotService;

    // Check if user is slot manager
    private boolean isSlotManager(HttpSession session) {
        Boolean isAdmin = (Boolean) session.getAttribute("isAdmin");
        String role = (String) session.getAttribute("adminRole");
        return isAdmin != null && isAdmin && "SLOT_MANAGER".equals(role);
    }

    @GetMapping("/dashboard")
    public String showDashboard(HttpSession session, Model model) {
        if (!isSlotManager(session)) {
            return "redirect:/admin/login";
        }

        // Get all slots for statistics calculation
        List<ParkingSlot> allSlots = parkingSlotService.getAllSlots();
        List<ParkingLot> availableLots = parkingSlotService.getAvailableLotsForSlots();
        
        // Calculate actual statistics
        long totalSlots = allSlots.size();
        long availableSlots = allSlots.stream().mapToLong(slot
                -> slot.getSlotStatus() == ParkingSlot.SlotStatus.AVAILABLE ? 1 : 0).sum();
        long vipSlotsCount = allSlots.stream().mapToLong(slot
                -> slot.getSlotSection() == ParkingSlot.SlotSection.VIP ? 1 : 0).sum();

        // Calculate real-time statistics for each lot (for dashboard lot preview cards)
        Map<Long, ParkingSlotService.SlotStatistics> lotStatistics = new HashMap<>();
        for (ParkingLot lot : availableLots) {
            ParkingSlotService.SlotStatistics stats = parkingSlotService.getSlotStatistics(lot.getId());
            lotStatistics.put(lot.getId(), stats);
        }

        // Add statistics to model
        model.addAttribute("totalSlots", totalSlots);
        model.addAttribute("availableSlots", availableSlots);
        model.addAttribute("vipSlotsCount", vipSlotsCount);
        model.addAttribute("availableLots", availableLots);
        model.addAttribute("lotStatistics", lotStatistics);

        return "admin/slot-manager/dashboard";
    }

    @GetMapping("/slots")
    public String viewAllSlots(HttpSession session, Model model) {
        if (!isSlotManager(session)) {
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

        return "admin/slot-manager/slots";
    }

    @GetMapping("/slots-lots")
    public String viewAvailableLots(HttpSession session, Model model) {
        if (!isSlotManager(session)) {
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
        return "admin/slot-manager/slots-lots";
    }

    @GetMapping("/lot/{lotId}/slots")
    public String viewLotSlots(@PathVariable Long lotId, HttpSession session, Model model,
            RedirectAttributes redirectAttributes) {
        if (!isSlotManager(session)) {
            return "redirect:/admin/login";
        }

        Optional<ParkingLot> lotOpt = parkingLotService.getParkingLotById(lotId);
        if (lotOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Parking lot not found!");
            return "redirect:/admin/slot-manager/slots-lots";
        }

        model.addAttribute("lot", lotOpt.get());
        model.addAttribute("slots", parkingSlotService.getSlotsByLotId(lotId));
        model.addAttribute("statistics", parkingSlotService.getSlotStatistics(lotId));

        return "admin/slot-manager/view-lot-slots";  // Fixed template name
    }

    @GetMapping("/lot/{lotId}/generate")
    public String showGenerateForm(@PathVariable Long lotId, HttpSession session, Model model,
            RedirectAttributes redirectAttributes) {
        if (!isSlotManager(session)) {
            return "redirect:/admin/login";
        }

        try {
            Optional<ParkingLot> lotOpt = parkingLotService.getParkingLotById(lotId);
            if (lotOpt.isEmpty()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Parking lot not found!");
                return "redirect:/admin/slot-manager/slots-lots";
            }

            ParkingLot lot = lotOpt.get();

            // Debug logging
            System.out.println("Lot ID: " + lotId);
            System.out.println("Lot Total Slots: " + lot.getTotalSlots());

            // Get capacity info
            ParkingSlotService.SlotCapacityInfo capacityInfo = parkingSlotService.getSlotCapacityInfo(lotId);
            System.out.println("Capacity Info - Max: " + capacityInfo.getMaxCapacity()
                    + ", Current: " + capacityInfo.getCurrentSlots()
                    + ", Available: " + capacityInfo.getAvailableCapacity());

            // Add all required attributes
            model.addAttribute("lot", lot);
            model.addAttribute("sections", SlotSection.values());
            model.addAttribute("capacityInfo", capacityInfo);
            model.addAttribute("existingSlots", parkingSlotService.getSlotsByLotId(lotId));

            return "admin/slot-manager/generate-slots";

        } catch (Exception e) {
            System.err.println("Error in showGenerateForm: " + e.getMessage());
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("errorMessage", "Error loading page: " + e.getMessage());
            return "redirect:/admin/slot-manager/slots-lots";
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
        if (!isSlotManager(session)) {
            return "redirect:/admin/login";
        }

        try {
            List<ParkingSlot> generatedSlots;

            if (replace) {
                // Replace existing section
                generatedSlots = parkingSlotService.replaceSlotSection(lotId, section, numberOfSlots, slotsPerRow);
                redirectAttributes.addFlashAttribute("successMessage",
                        "Successfully replaced " + section.getDisplayName() + " with " + generatedSlots.size() + " new slots");
            } else {
                // Generate new slots
                generatedSlots = parkingSlotService.generateSlotsForSection(lotId, section, numberOfSlots, slotsPerRow);
                redirectAttributes.addFlashAttribute("successMessage",
                        "Successfully generated " + generatedSlots.size() + " slots for " + section.getDisplayName());
            }

        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/admin/slot-manager/lot/" + lotId + "/generate";
        }

        return "redirect:/admin/slot-manager/lot/" + lotId + "/slots";
    }

    @PostMapping("/slot/{slotId}/delete")
    public String deleteSlot(@PathVariable Long slotId, HttpSession session,
            RedirectAttributes redirectAttributes) {
        if (!isSlotManager(session)) {
            return "redirect:/admin/login";
        }

        try {
            // Get lot ID before deletion
            Optional<ParkingSlot> slotOpt = parkingSlotService.getSlotById(slotId);
            if (slotOpt.isEmpty()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Slot not found!");
                return "redirect:/admin/slot-manager/slots-lots";
            }

            Long lotId = slotOpt.get().getParkingLot().getId();
            String slotNumber = slotOpt.get().getSlotNumber();

            parkingSlotService.deleteSlot(slotId);

            redirectAttributes.addFlashAttribute("successMessage",
                    "Successfully deleted slot: " + slotNumber);

            return "redirect:/admin/slot-manager/lot/" + lotId + "/slots";

        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            redirectAttributes.addFlashAttribute("errorMessage", 
                    "Cannot delete this slot because it has existing reservations in the system. " +
                    "The slot may have historical reservation data that must be preserved. " +
                    "Please contact system administrator if this slot needs to be decommissioned.");
            return "redirect:/admin/slot-manager/slots-lots";
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/admin/slot-manager/slots-lots";
        }
    }

    @PostMapping("/lot/{lotId}/section/{section}/delete")
    public String deleteSectionSlots(@PathVariable Long lotId, @PathVariable SlotSection section,
            HttpSession session, RedirectAttributes redirectAttributes) {
        if (!isSlotManager(session)) {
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

        return "redirect:/admin/slot-manager/lot/" + lotId + "/slots";
    }
}
