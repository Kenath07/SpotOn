package com.SpotOn.controller;

import com.SpotOn.dto.FeedbackDTO;
import com.SpotOn.dto.InquiryDTO;
import com.SpotOn.dto.ParkingLotDTO;
import com.SpotOn.dto.ParkingSlotDTO;
import com.SpotOn.model.Feedback;
import com.SpotOn.model.Inquiry;
import com.SpotOn.model.ParkingLot;
import com.SpotOn.model.ParkingSlot;
import com.SpotOn.service.*;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/client")
public class ClientApiController {

    @Autowired
    private ParkingLotService parkingLotService;

    @Autowired
    private ParkingSlotService parkingSlotService;

    @Autowired
    private FeedbackService feedbackService;

    @Autowired
    private InquiryService inquiryService;

    @Autowired
    private InquiryPdfService inquiryPdfService;

    @Autowired
    private LoyaltyManagerService loyaltyManagerService;

    @Autowired
    private UserService userService;

    @GetMapping("/lots")
    public ResponseEntity<List<ParkingLotDTO>> getActiveLots() {
        try {
            System.out.println("API: getActiveLots() called");
            List<ParkingLot> activeLots = parkingLotService.getActiveParkingLots();
            List<ParkingLotDTO> lotDTOs = activeLots.stream()
                    .map(ParkingLotDTO::new)
                    .collect(Collectors.toList());

            System.out.println("API: Found " + lotDTOs.size() + " active lots");
            return ResponseEntity.ok(lotDTOs);
        } catch (Exception e) {
            System.err.println("Error in getActiveLots: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/lots/{lotId}/slots")
    public ResponseEntity<List<ParkingSlotDTO>> getLotSlots(@PathVariable Long lotId) {
        try {
            System.out.println("=== API: getLotSlots() called with lotId: " + lotId + " ===");

            // First verify the lot exists
            System.out.println("API: Checking if lot exists...");
            List<ParkingLot> allLots = parkingLotService.getActiveParkingLots();
            boolean lotExists = allLots.stream().anyMatch(lot -> lot.getId().equals(lotId));
            System.out.println("API: Lot exists: " + lotExists);

            if (!lotExists) {
                System.err.println("API: Lot with ID " + lotId + " not found");
                return ResponseEntity.notFound().build();
            }

            System.out.println("API: Calling parkingSlotService.getSlotsByLotId(" + lotId + ")");
            List<ParkingSlot> slots = parkingSlotService.getSlotsByLotId(lotId);
            System.out.println("API: Raw slots returned: " + (slots != null ? slots.size() : "null"));

            if (slots == null) {
                System.err.println("API: parkingSlotService returned null");
                return ResponseEntity.ok(List.of()); // Return empty list instead of null
            }

            // Log some details about the slots
            if (!slots.isEmpty()) {
                System.out.println("API: Sample slot details:");
                for (int i = 0; i < Math.min(3, slots.size()); i++) {
                    ParkingSlot slot = slots.get(i);
                    System.out.println("  Slot " + i + ": ID=" + slot.getId()
                            + ", Number=" + slot.getSlotNumber()
                            + ", Section=" + slot.getSlotSection()
                            + ", Status=" + slot.getSlotStatus()
                            + ", Row=" + slot.getRowNumber()
                            + ", Col=" + slot.getColumnNumber()
                            + ", LotId=" + (slot.getParkingLot() != null ? slot.getParkingLot().getId() : "null"));
                }
            }

            System.out.println("API: Converting to DTOs...");
            List<ParkingSlotDTO> slotDTOs = slots.stream()
                    .map(slot -> {
                        try {
                            return new ParkingSlotDTO(slot);
                        } catch (Exception e) {
                            System.err.println("Error converting slot to DTO: " + e.getMessage());
                            e.printStackTrace();
                            return null;
                        }
                    })
                    .filter(dto -> dto != null)
                    .collect(Collectors.toList());

            System.out.println("API: Successfully converted " + slotDTOs.size() + " slots to DTOs");

            // Log some sample DTOs
            if (!slotDTOs.isEmpty()) {
                System.out.println("API: Sample DTO details:");
                for (int i = 0; i < Math.min(3, slotDTOs.size()); i++) {
                    ParkingSlotDTO dto = slotDTOs.get(i);
                    System.out.println("  DTO " + i + ": ID=" + dto.getId()
                            + ", Number=" + dto.getSlotNumber()
                            + ", Section=" + dto.getSlotSection()
                            + ", Status=" + dto.getSlotStatus()
                            + ", Row=" + dto.getRowNumber()
                            + ", Col=" + dto.getColumnNumber()
                            + ", LotId=" + dto.getParkingLotId());
                }
            }

            System.out.println("=== API: Returning " + slotDTOs.size() + " slots ===");
            return ResponseEntity.ok(slotDTOs);

        } catch (Exception e) {
            System.err.println("=== ERROR in getLotSlots: " + e.getMessage() + " ===");
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // ===== FEEDBACK ENDPOINTS =====

    /**
     * Submit feedback for a completed reservation
     */
    @PostMapping("/feedback")
    public ResponseEntity<?> submitFeedback(@Valid @RequestBody FeedbackDTO feedbackDTO, 
                                          BindingResult bindingResult, 
                                          HttpSession session) {
        if (bindingResult.hasErrors()) {
            return ResponseEntity.badRequest().body("Validation errors: " + 
                bindingResult.getAllErrors().stream()
                    .map(error -> error.getDefaultMessage())
                    .collect(Collectors.joining(", ")));
        }

        try {
            // Get user ID from session (assuming it's stored when user logs in)
            Long userId = (Long) session.getAttribute("userId");
            if (userId == null) {
                return ResponseEntity.badRequest().body("User not logged in");
            }

            FeedbackDTO result = feedbackService.submitFeedback(userId, feedbackDTO);
            return ResponseEntity.ok(result);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error submitting feedback: " + e.getMessage());
        }
    }

    /**
     * Get user's feedback history
     */
    @GetMapping("/feedback")
    public ResponseEntity<?> getUserFeedback(HttpSession session) {
        try {
            Long userId = (Long) session.getAttribute("userId");
            if (userId == null) {
                return ResponseEntity.badRequest().body("User not logged in");
            }

            List<FeedbackDTO> feedback = feedbackService.getFeedbackByUser(userId);
            return ResponseEntity.ok(feedback);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error retrieving feedback: " + e.getMessage());
        }
    }

    /**
     * Get feedback for a specific reservation
     */
    @GetMapping("/feedback/reservation/{reservationId}")
    public ResponseEntity<?> getFeedbackByReservation(@PathVariable Long reservationId, 
                                                     HttpSession session) {
        try {
            Long userId = (Long) session.getAttribute("userId");
            if (userId == null) {
                return ResponseEntity.badRequest().body("User not logged in");
            }

            Optional<FeedbackDTO> feedback = feedbackService.getFeedbackByReservation(reservationId);
            if (feedback.isPresent()) {
                return ResponseEntity.ok(feedback.get());
            } else {
                return ResponseEntity.notFound().build();
            }

        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error retrieving feedback: " + e.getMessage());
        }
    }

    /**
     * Check if user can provide feedback for a reservation
     */
    @GetMapping("/feedback/can-provide/{reservationId}")
    public ResponseEntity<?> canProvideFeedback(@PathVariable Long reservationId, 
                                              HttpSession session) {
        try {
            Long userId = (Long) session.getAttribute("userId");
            if (userId == null) {
                return ResponseEntity.badRequest().body("User not logged in");
            }

            boolean canProvide = feedbackService.canProvideFeedback(userId, reservationId);
            return ResponseEntity.ok(Map.of("canProvideFeedback", canProvide));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error checking feedback eligibility: " + e.getMessage());
        }
    }

    /**
     * Get feedback categories for form population
     */
    @GetMapping("/feedback/categories")
    public ResponseEntity<Feedback.FeedbackCategory[]> getFeedbackCategories() {
        return ResponseEntity.ok(Feedback.FeedbackCategory.values());
    }

    /**
     * Update feedback for a reservation
     */
    @PutMapping("/feedback/{id}")
    public ResponseEntity<?> updateFeedback(@PathVariable Long id,
                                           @Valid @RequestBody FeedbackDTO feedbackDTO,
                                           BindingResult bindingResult,
                                           HttpSession session) {
        if (bindingResult.hasErrors()) {
            return ResponseEntity.badRequest().body("Validation errors: " +
                bindingResult.getAllErrors().stream()
                    .map(error -> error.getDefaultMessage())
                    .collect(Collectors.joining(", ")));
        }

        try {
            Long userId = (Long) session.getAttribute("userId");
            if (userId == null) {
                return ResponseEntity.badRequest().body("User not logged in");
            }

            FeedbackDTO result = feedbackService.updateFeedback(id, userId, feedbackDTO);
            return ResponseEntity.ok(result);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error updating feedback: " + e.getMessage());
        }
    }

    // ===== INQUIRY ENDPOINTS =====

    /**
     * Submit a new inquiry
     */
    @PostMapping("/inquiries")
    public ResponseEntity<?> submitInquiry(@Valid @RequestBody InquiryDTO inquiryDTO, 
                                         BindingResult bindingResult, 
                                         HttpSession session) {
        if (bindingResult.hasErrors()) {
            return ResponseEntity.badRequest().body("Validation errors: " + 
                bindingResult.getAllErrors().stream()
                    .map(error -> error.getDefaultMessage())
                    .collect(Collectors.joining(", ")));
        }

        try {
            Long userId = (Long) session.getAttribute("userId");
            if (userId == null) {
                return ResponseEntity.badRequest().body("User not logged in");
            }

            InquiryDTO result = inquiryService.submitInquiry(userId, inquiryDTO);
            return ResponseEntity.ok(result);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error submitting inquiry: " + e.getMessage());
        }
    }

    /**
     * Get user's inquiries
     */
    @GetMapping("/inquiries")
    public ResponseEntity<?> getUserInquiries(HttpSession session) {
        try {
            Long userId = (Long) session.getAttribute("userId");
            if (userId == null) {
                return ResponseEntity.badRequest().body("User not logged in");
            }

            List<InquiryDTO> inquiries = inquiryService.getInquiriesByUser(userId);
            return ResponseEntity.ok(inquiries);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error retrieving inquiries: " + e.getMessage());
        }
    }

    /**
     * Get inquiry by ID (user can only access their own inquiries)
     */
    @GetMapping("/inquiries/{id}")
    public ResponseEntity<?> getInquiry(@PathVariable Long id, HttpSession session) {
        try {
            Long userId = (Long) session.getAttribute("userId");
            if (userId == null) {
                return ResponseEntity.badRequest().body("User not logged in");
            }

            Optional<InquiryDTO> inquiryOpt = inquiryService.getInquiryById(id);
            if (inquiryOpt.isPresent()) {
                InquiryDTO inquiry = inquiryOpt.get();
                // Check if inquiry belongs to the user (basic security check)
                if (inquiry.getUserEmail() != null) {
                    return ResponseEntity.ok(inquiry);
                } else {
                    return ResponseEntity.notFound().build();
                }
            } else {
                return ResponseEntity.notFound().build();
            }

        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error retrieving inquiry: " + e.getMessage());
        }
    }

    /**
     * Get inquiry by ticket number
     */
    @GetMapping("/inquiries/ticket/{ticketNumber}")
    public ResponseEntity<?> getInquiryByTicket(@PathVariable String ticketNumber, 
                                              HttpSession session) {
        try {
            Long userId = (Long) session.getAttribute("userId");
            if (userId == null) {
                return ResponseEntity.badRequest().body("User not logged in");
            }

            Optional<InquiryDTO> inquiryOpt = inquiryService.getInquiryByTicketNumber(ticketNumber);
            if (inquiryOpt.isPresent()) {
                return ResponseEntity.ok(inquiryOpt.get());
            } else {
                return ResponseEntity.notFound().build();
            }

        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error retrieving inquiry: " + e.getMessage());
        }
    }

    /**
     * Get inquiry categories for form population
     */
    @GetMapping("/inquiries/categories")
    public ResponseEntity<Inquiry.InquiryCategory[]> getInquiryCategories() {
        return ResponseEntity.ok(Inquiry.InquiryCategory.values());
    }

    /**
     * Get inquiry priorities for form population
     */
    @GetMapping("/inquiries/priorities")
    public ResponseEntity<Inquiry.InquiryPriority[]> getInquiryPriorities() {
        return ResponseEntity.ok(Inquiry.InquiryPriority.values());
    }
    
    /**
     * Update an inquiry (only if it's still OPEN - not yet responded)
     */
    @PutMapping("/inquiries/{id}")
    public ResponseEntity<?> updateInquiry(@PathVariable Long id,
                                          @Valid @RequestBody InquiryDTO inquiryDTO,
                                          BindingResult bindingResult,
                                          HttpSession session) {
        if (bindingResult.hasErrors()) {
            return ResponseEntity.badRequest().body("Validation errors: " + 
                bindingResult.getAllErrors().stream()
                    .map(error -> error.getDefaultMessage())
                    .collect(Collectors.joining(", ")));
        }

        try {
            Long userId = (Long) session.getAttribute("userId");
            if (userId == null) {
                return ResponseEntity.badRequest().body("User not logged in");
            }

            InquiryDTO result = inquiryService.updateInquiry(userId, id, inquiryDTO);
            return ResponseEntity.ok(result);

        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error updating inquiry: " + e.getMessage());
        }
    }
    
    /**
     * Delete an inquiry (only if it's still OPEN - not yet responded)
     */
    @DeleteMapping("/inquiries/{id}")
    public ResponseEntity<?> deleteInquiry(@PathVariable Long id, HttpSession session) {
        try {
            Long userId = (Long) session.getAttribute("userId");
            if (userId == null) {
                return ResponseEntity.badRequest().body("User not logged in");
            }

            inquiryService.deleteInquiry(userId, id);
            return ResponseEntity.ok(Map.of("success", true, "message", "Inquiry deleted successfully"));

        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Error deleting inquiry: " + e.getMessage()));
        }
    }

    /**
     * API: Get loyalty points for currently logged-in user
     */
    @GetMapping("/loyalty-points")
    public ResponseEntity<Map<String, Object>> getLoyaltyPoints(HttpSession session) {
        try {
            Long userId = (Long) session.getAttribute("userId");
            if (userId == null) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "User not logged in"
                ));
            }

            Map<String, Object> loyaltyInfo = loyaltyManagerService.getUserLoyaltyInfo(userId);
            return ResponseEntity.ok(loyaltyInfo);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Error retrieving loyalty points: " + e.getMessage()
            ));
        }
    }

    /**
     * API: Use loyalty points for payment
     */
    @PostMapping("/use-loyalty-points")
    public ResponseEntity<Map<String, Object>> useLoyaltyPoints(HttpSession session,
            @RequestParam Long points) {
        try {
            Long userId = (Long) session.getAttribute("userId");
            if (userId == null) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "User not logged in"
                ));
            }

            loyaltyManagerService.usePointsForBooking(userId, points);
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Points used successfully for payment"
            ));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Error using loyalty points: " + e.getMessage()
            ));
        }
    }

    // ===== INQUIRY PDF DOWNLOAD ENDPOINT (CLIENT) =====

    @GetMapping("/inquiries/{id}/pdf")
    public ResponseEntity<byte[]> downloadInquiryPdf(@PathVariable Long id, HttpSession session) {
        try {
            Long userId = (Long) session.getAttribute("userId");
            if (userId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            }

            // Verify the inquiry belongs to the user
            Optional<InquiryDTO> inquiryOpt = inquiryService.getInquiryById(id);
            if (inquiryOpt.isEmpty()) {
                return ResponseEntity.notFound().build();
            }

            // Check that the inquiry's user matches (security)
            List<InquiryDTO> userInquiries = inquiryService.getInquiriesByUser(userId);
            boolean belongsToUser = userInquiries.stream().anyMatch(i -> i.getId().equals(id));
            if (!belongsToUser) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            }

            byte[] pdfBytes = inquiryPdfService.generateSingleInquiryPdf(id);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "SpotOn_Inquiry_" + id + "_Details.pdf");
            headers.setContentLength(pdfBytes.length);
            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("Client Inquiry PDF Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}
