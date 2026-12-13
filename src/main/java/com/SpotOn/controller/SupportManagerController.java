package com.SpotOn.controller;

import com.SpotOn.dto.FeedbackDTO;
import com.SpotOn.dto.FeedbackResponseDTO;
import com.SpotOn.dto.InquiryDTO;
import com.SpotOn.dto.InquiryResponseDTO;
import com.SpotOn.model.Feedback;
import com.SpotOn.model.Inquiry;
import com.SpotOn.service.FeedbackPdfService;
import com.SpotOn.service.FeedbackService;
import com.SpotOn.service.InquiryPdfService;
import com.SpotOn.service.InquiryService;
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

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/admin/support-manager")
public class SupportManagerController {

    @Autowired
    private FeedbackService feedbackService;

    @Autowired
    private InquiryService inquiryService;

    @Autowired
    private InquiryPdfService inquiryPdfService;

    @Autowired
    private FeedbackPdfService feedbackPdfService;

    // Helper method to check admin role
    private boolean hasRole(HttpSession session, String requiredRole) {
        Boolean isAdmin = (Boolean) session.getAttribute("isAdmin");
        String userRole = (String) session.getAttribute("adminRole");
        return isAdmin != null && isAdmin && requiredRole.equals(userRole);
    }

    /**
     * Support Manager Dashboard
     */
    @GetMapping("/dashboard")
    public String dashboard(HttpSession session, Model model) {
        if (!hasRole(session, "SUPPORT_MANAGER")) {
            return "redirect:/admin/login";
        }
        
        try {
            // Get statistics
            FeedbackService.FeedbackStatistics feedbackStats = feedbackService.getFeedbackStatistics();
            InquiryService.InquiryStatistics inquiryStats = inquiryService.getInquiryStatistics();
            
            // Get recent items
            List<FeedbackDTO> recentFeedback = feedbackService.getRecentFeedback();
            List<InquiryDTO> recentInquiries = inquiryService.getRecentInquiries();
            List<InquiryDTO> urgentInquiries = inquiryService.getUrgentInquiries();
            List<InquiryDTO> awaitingResponse = inquiryService.getInquiriesAwaitingResponse();

            // Add to model
            model.addAttribute("feedbackStats", feedbackStats);
            model.addAttribute("inquiryStats", inquiryStats);
            model.addAttribute("recentFeedback", recentFeedback);
            model.addAttribute("recentInquiries", recentInquiries);
            model.addAttribute("urgentInquiries", urgentInquiries);
            model.addAttribute("awaitingResponse", awaitingResponse);

        } catch (Exception e) {
            model.addAttribute("error", "Error loading dashboard: " + e.getMessage());
        }
        
        return "admin/support-manager/dashboard";
    }

    /**
     * Feedback Management Page
     */
    @GetMapping("/feedback")
    public String feedbackPage(
            HttpSession session,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Integer rating,
            Model model) {
        
        if (!hasRole(session, "SUPPORT_MANAGER")) {
            return "redirect:/admin/login";
        }
        
        try {
            List<FeedbackDTO> feedbackList;
            
            if (search != null && !search.trim().isEmpty()) {
                feedbackList = feedbackService.searchFeedback(search.trim());
            } else if (category != null && !category.isEmpty()) {
                feedbackList = feedbackService.getFeedbackByCategory(Feedback.FeedbackCategory.valueOf(category));
            } else if (rating != null) {
                feedbackList = feedbackService.getFeedbackByRating(rating);
            } else {
                feedbackList = feedbackService.getAllFeedback();
            }

            // Get statistics
            FeedbackService.FeedbackStatistics stats = feedbackService.getFeedbackStatistics();
            
            model.addAttribute("feedbackList", feedbackList);
            model.addAttribute("feedbackStats", stats);
            model.addAttribute("search", search);
            model.addAttribute("selectedCategory", category);
            model.addAttribute("selectedRating", rating);
            model.addAttribute("categories", Feedback.FeedbackCategory.values());

        } catch (Exception e) {
            model.addAttribute("error", "Error loading feedback: " + e.getMessage());
        }
        
        return "admin/support-manager/feedback";
    }

    /**
     * Inquiry Management Page
     */
    @GetMapping("/inquiries")
    public String inquiriesPage(
            HttpSession session,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String priority,
            Model model) {
        
        if (!hasRole(session, "SUPPORT_MANAGER")) {
            return "redirect:/admin/login";
        }
        
        try {
            List<InquiryDTO> inquiryList;
            
            if (search != null && !search.trim().isEmpty()) {
                inquiryList = inquiryService.searchInquiries(search.trim());
            } else if (status != null && !status.isEmpty()) {
                inquiryList = inquiryService.getInquiriesByStatus(Inquiry.InquiryStatus.valueOf(status));
            } else if (category != null && !category.isEmpty()) {
                inquiryList = inquiryService.getInquiriesByCategory(Inquiry.InquiryCategory.valueOf(category));
            } else if (priority != null && !priority.isEmpty()) {
                inquiryList = inquiryService.getInquiriesByPriority(Inquiry.InquiryPriority.valueOf(priority));
            } else {
                inquiryList = inquiryService.getAllInquiries();
            }

            // Get statistics
            InquiryService.InquiryStatistics stats = inquiryService.getInquiryStatistics();
            
            model.addAttribute("inquiryList", inquiryList);
            model.addAttribute("inquiryStats", stats);
            model.addAttribute("search", search);
            model.addAttribute("selectedStatus", status);
            model.addAttribute("selectedCategory", category);
            model.addAttribute("selectedPriority", priority);
            model.addAttribute("statuses", Inquiry.InquiryStatus.values());
            model.addAttribute("categories", Inquiry.InquiryCategory.values());
            model.addAttribute("priorities", Inquiry.InquiryPriority.values());

        } catch (Exception e) {
            model.addAttribute("error", "Error loading inquiries: " + e.getMessage());
        }
        
        return "admin/support-manager/inquiries";
    }

    /**
     * View Individual Inquiry
     */
    @GetMapping("/inquiry/{id}")
    public String viewInquiry(@PathVariable Long id, HttpSession session, Model model) {
        if (!hasRole(session, "SUPPORT_MANAGER")) {
            return "redirect:/admin/login";
        }
        
        try {
            Optional<InquiryDTO> inquiryOpt = inquiryService.getInquiryById(id);
            if (inquiryOpt.isPresent()) {
                model.addAttribute("inquiry", inquiryOpt.get());
                model.addAttribute("responseForm", new InquiryResponseDTO());
                model.addAttribute("statuses", Inquiry.InquiryStatus.values());
                model.addAttribute("priorities", Inquiry.InquiryPriority.values());
            } else {
                model.addAttribute("error", "Inquiry not found");
            }
        } catch (Exception e) {
            model.addAttribute("error", "Error loading inquiry: " + e.getMessage());
        }
        
        return "admin/support-manager/inquiry-detail";
    }

    /**
     * Respond to Inquiry
     */
    @PostMapping("/inquiry/{id}/respond")
    public String respondToInquiry(
            @PathVariable Long id,
            HttpSession session,
            @Valid @ModelAttribute("responseForm") InquiryResponseDTO responseDTO,
            BindingResult bindingResult,
            Model model) {
        
        if (!hasRole(session, "SUPPORT_MANAGER")) {
            return "redirect:/admin/login";
        }
        
        if (bindingResult.hasErrors()) {
            try {
                Optional<InquiryDTO> inquiryOpt = inquiryService.getInquiryById(id);
                if (inquiryOpt.isPresent()) {
                    model.addAttribute("inquiry", inquiryOpt.get());
                    model.addAttribute("statuses", Inquiry.InquiryStatus.values());
                    model.addAttribute("priorities", Inquiry.InquiryPriority.values());
                }
            } catch (Exception e) {
                model.addAttribute("error", "Error loading inquiry: " + e.getMessage());
            }
            return "admin/support-manager/inquiry-detail";
        }

        try {
            inquiryService.respondToInquiry(id, responseDTO);
            return "redirect:/admin/support-manager/inquiry/" + id + "?success=Response sent successfully";
        } catch (Exception e) {
            model.addAttribute("error", "Error sending response: " + e.getMessage());
            try {
                Optional<InquiryDTO> inquiryOpt = inquiryService.getInquiryById(id);
                if (inquiryOpt.isPresent()) {
                    model.addAttribute("inquiry", inquiryOpt.get());
                    model.addAttribute("statuses", Inquiry.InquiryStatus.values());
                    model.addAttribute("priorities", Inquiry.InquiryPriority.values());
                }
            } catch (Exception ex) {
                model.addAttribute("error", "Error loading inquiry: " + ex.getMessage());
            }
            return "admin/support-manager/inquiry-detail";
        }
    }

    /**
     * Update Inquiry Status (API endpoint)
     */
    @PostMapping("/api/inquiry/{id}/status")
    @ResponseBody
    public ResponseEntity<?> updateInquiryStatus(
            @PathVariable Long id,
            @RequestParam String status,
            HttpSession session) {
        
        if (!hasRole(session, "SUPPORT_MANAGER")) {
            return ResponseEntity.status(401).body("Unauthorized");
        }
        
        try {
            Inquiry.InquiryStatus inquiryStatus = Inquiry.InquiryStatus.valueOf(status);
            InquiryDTO updatedInquiry = inquiryService.updateInquiryStatus(id, inquiryStatus);
            return ResponseEntity.ok(updatedInquiry);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body("Invalid status: " + status);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error updating status: " + e.getMessage());
        }
    }

    /**
     * Update Inquiry Priority (API endpoint)
     */
    @PostMapping("/api/inquiry/{id}/priority")
    @ResponseBody
    public ResponseEntity<?> updateInquiryPriority(
            @PathVariable Long id,
            @RequestParam String priority) {
        
        try {
            Inquiry.InquiryPriority inquiryPriority = Inquiry.InquiryPriority.valueOf(priority);
            InquiryDTO updatedInquiry = inquiryService.updateInquiryPriority(id, inquiryPriority);
            return ResponseEntity.ok(updatedInquiry);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body("Invalid priority: " + priority);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error updating priority: " + e.getMessage());
        }
    }

    /**
     * Get Open Inquiries (API endpoint)
     */
    @GetMapping("/api/inquiries/open")
    @ResponseBody
    public ResponseEntity<List<InquiryDTO>> getOpenInquiries() {
        try {
            List<InquiryDTO> openInquiries = inquiryService.getOpenInquiries();
            return ResponseEntity.ok(openInquiries);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Get Urgent Inquiries (API endpoint)
     */
    @GetMapping("/api/inquiries/urgent")
    @ResponseBody
    public ResponseEntity<List<InquiryDTO>> getUrgentInquiries() {
        try {
            List<InquiryDTO> urgentInquiries = inquiryService.getUrgentInquiries();
            return ResponseEntity.ok(urgentInquiries);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Get Feedback Statistics (API endpoint)
     */
    @GetMapping("/api/feedback/stats")
    @ResponseBody
    public ResponseEntity<FeedbackService.FeedbackStatistics> getFeedbackStats() {
        try {
            FeedbackService.FeedbackStatistics stats = feedbackService.getFeedbackStatistics();
            return ResponseEntity.ok(stats);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Get Inquiry Statistics (API endpoint)
     */
    @GetMapping("/api/inquiry/stats")
    @ResponseBody
    public ResponseEntity<InquiryService.InquiryStatistics> getInquiryStats() {
        try {
            InquiryService.InquiryStatistics stats = inquiryService.getInquiryStatistics();
            return ResponseEntity.ok(stats);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Search Feedback (API endpoint)
     */
    @GetMapping("/api/feedback/search")
    @ResponseBody
    public ResponseEntity<List<FeedbackDTO>> searchFeedback(@RequestParam String query) {
        try {
            List<FeedbackDTO> results = feedbackService.searchFeedback(query);
            return ResponseEntity.ok(results);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Search Inquiries (API endpoint)
     */
    @GetMapping("/api/inquiries/search")
    @ResponseBody
    public ResponseEntity<List<InquiryDTO>> searchInquiries(@RequestParam String query) {
        try {
            List<InquiryDTO> results = inquiryService.searchInquiries(query);
            return ResponseEntity.ok(results);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Get Inquiry Details for Modal (API endpoint)
     */
    @GetMapping("/api/inquiry/{id}/details")
    @ResponseBody
    public ResponseEntity<?> getInquiryDetails(@PathVariable Long id, HttpSession session) {
        if (!hasRole(session, "SUPPORT_MANAGER")) {
            return ResponseEntity.status(401).body("Unauthorized");
        }
        
        try {
            Optional<InquiryDTO> inquiryOpt = inquiryService.getInquiryById(id);
            if (inquiryOpt.isPresent()) {
                return ResponseEntity.ok(inquiryOpt.get());
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error loading inquiry: " + e.getMessage());
        }
    }

    /**
     * Delete Feedback (API endpoint)
     */
    @DeleteMapping("/api/feedback/{id}")
    @ResponseBody
    public ResponseEntity<?> deleteFeedback(@PathVariable Long id) {
        try {
            feedbackService.deleteFeedback(id);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error deleting feedback: " + e.getMessage());
        }
    }

    /**
     * Get Feedback Details (API endpoint for modal)
     */
    @GetMapping("/api/feedback/{id}/details")
    @ResponseBody
    public ResponseEntity<?> getFeedbackDetails(@PathVariable Long id, HttpSession session) {
        if (!hasRole(session, "SUPPORT_MANAGER")) {
            return ResponseEntity.status(401).body("Unauthorized");
        }

        try {
            Optional<FeedbackDTO> feedbackOpt = feedbackService.getFeedbackById(id);
            if (feedbackOpt.isPresent()) {
                return ResponseEntity.ok(feedbackOpt.get());
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error loading feedback: " + e.getMessage());
        }
    }

    /**
     * Respond to Feedback (API endpoint)
     */
    @PostMapping("/api/feedback/{id}/respond")
    @ResponseBody
    public ResponseEntity<?> respondToFeedback(
            @PathVariable Long id,
            @RequestBody FeedbackResponseDTO responseDTO,
            HttpSession session) {

        if (!hasRole(session, "SUPPORT_MANAGER")) {
            return ResponseEntity.status(401).body("Unauthorized");
        }

        try {
            FeedbackDTO updatedFeedback = feedbackService.respondToFeedback(id, responseDTO);
            return ResponseEntity.ok(updatedFeedback);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error sending response: " + e.getMessage());
        }
    }

    /**
     * Delete Inquiry (API endpoint)
     */
    @DeleteMapping("/api/inquiry/{id}")
    @ResponseBody
    public ResponseEntity<?> deleteInquiry(@PathVariable Long id) {
        try {
            inquiryService.deleteInquiry(id);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error deleting inquiry: " + e.getMessage());
        }
    }

    // ===== INQUIRY PDF DOWNLOAD ENDPOINTS =====

    @GetMapping("/inquiries/pdf/inquiry/{id}")
    public ResponseEntity<byte[]> downloadSingleInquiryPdf(@PathVariable Long id, HttpSession session) {
        if (!hasRole(session, "SUPPORT_MANAGER")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            byte[] pdfBytes = inquiryPdfService.generateSingleInquiryPdf(id);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "SpotOn_Inquiry_" + id + "_Details.pdf");
            headers.setContentLength(pdfBytes.length);
            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("Inquiry PDF Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/inquiries/pdf/daily")
    public ResponseEntity<byte[]> downloadDailyInquiriesPdf(HttpSession session) {
        if (!hasRole(session, "SUPPORT_MANAGER")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            byte[] pdfBytes = inquiryPdfService.generateDailyInquiriesPdf();
            String date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "SpotOn_Daily_Inquiries_" + date + ".pdf");
            headers.setContentLength(pdfBytes.length);
            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("Daily Inquiries PDF Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/inquiries/pdf/weekly")
    public ResponseEntity<byte[]> downloadWeeklyInquiriesPdf(HttpSession session) {
        if (!hasRole(session, "SUPPORT_MANAGER")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            byte[] pdfBytes = inquiryPdfService.generateWeeklyInquiriesPdf();
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "SpotOn_Weekly_Inquiries_Report.pdf");
            headers.setContentLength(pdfBytes.length);
            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("Weekly Inquiries PDF Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/inquiries/pdf/monthly")
    public ResponseEntity<byte[]> downloadMonthlyInquiriesPdf(HttpSession session) {
        if (!hasRole(session, "SUPPORT_MANAGER")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            byte[] pdfBytes = inquiryPdfService.generateMonthlyInquiriesPdf();
            String month = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "SpotOn_Monthly_Inquiries_" + month + ".pdf");
            headers.setContentLength(pdfBytes.length);
            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("Monthly Inquiries PDF Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/inquiries/pdf/custom")
    public ResponseEntity<byte[]> downloadCustomDateRangeInquiriesPdf(
            @RequestParam String startDate,
            @RequestParam String endDate,
            HttpSession session) {
        if (!hasRole(session, "SUPPORT_MANAGER")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            LocalDateTime start = LocalDate.parse(startDate).atStartOfDay();
            LocalDateTime end = LocalDate.parse(endDate).atTime(23, 59, 59);
            byte[] pdfBytes = inquiryPdfService.generateCustomDateRangeInquiriesPdf(start, end);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment",
                    "SpotOn_Inquiries_" + startDate + "_to_" + endDate + ".pdf");
            headers.setContentLength(pdfBytes.length);
            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("Custom Inquiries PDF Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/inquiries/pdf/all")
    public ResponseEntity<byte[]> downloadAllInquiriesPdf(HttpSession session) {
        if (!hasRole(session, "SUPPORT_MANAGER")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            byte[] pdfBytes = inquiryPdfService.generateAllInquiriesPdf();
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "SpotOn_Complete_Inquiry_History.pdf");
            headers.setContentLength(pdfBytes.length);
            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("All Inquiries PDF Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    // ===== FEEDBACK PDF DOWNLOAD ENDPOINTS =====

    @GetMapping("/feedback/pdf/feedback/{id}")
    public ResponseEntity<byte[]> downloadSingleFeedbackPdf(@PathVariable Long id, HttpSession session) {
        if (!hasRole(session, "SUPPORT_MANAGER")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            byte[] pdfBytes = feedbackPdfService.generateSingleFeedbackPdf(id);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "SpotOn_Feedback_" + id + "_Details.pdf");
            headers.setContentLength(pdfBytes.length);
            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("Feedback PDF Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/feedback/pdf/daily")
    public ResponseEntity<byte[]> downloadDailyFeedbackPdf(HttpSession session) {
        if (!hasRole(session, "SUPPORT_MANAGER")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            byte[] pdfBytes = feedbackPdfService.generateDailyFeedbackPdf();
            String date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "SpotOn_Daily_Feedback_" + date + ".pdf");
            headers.setContentLength(pdfBytes.length);
            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("Daily Feedback PDF Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/feedback/pdf/weekly")
    public ResponseEntity<byte[]> downloadWeeklyFeedbackPdf(HttpSession session) {
        if (!hasRole(session, "SUPPORT_MANAGER")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            byte[] pdfBytes = feedbackPdfService.generateWeeklyFeedbackPdf();
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "SpotOn_Weekly_Feedback_Report.pdf");
            headers.setContentLength(pdfBytes.length);
            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("Weekly Feedback PDF Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/feedback/pdf/monthly")
    public ResponseEntity<byte[]> downloadMonthlyFeedbackPdf(HttpSession session) {
        if (!hasRole(session, "SUPPORT_MANAGER")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            byte[] pdfBytes = feedbackPdfService.generateMonthlyFeedbackPdf();
            String month = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "SpotOn_Monthly_Feedback_" + month + ".pdf");
            headers.setContentLength(pdfBytes.length);
            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("Monthly Feedback PDF Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/feedback/pdf/custom")
    public ResponseEntity<byte[]> downloadCustomDateRangeFeedbackPdf(
            @RequestParam String startDate,
            @RequestParam String endDate,
            HttpSession session) {
        if (!hasRole(session, "SUPPORT_MANAGER")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            LocalDateTime start = LocalDate.parse(startDate).atStartOfDay();
            LocalDateTime end = LocalDate.parse(endDate).atTime(23, 59, 59);
            byte[] pdfBytes = feedbackPdfService.generateCustomDateRangeFeedbackPdf(start, end);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment",
                    "SpotOn_Feedback_" + startDate + "_to_" + endDate + ".pdf");
            headers.setContentLength(pdfBytes.length);
            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("Custom Feedback PDF Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/feedback/pdf/all")
    public ResponseEntity<byte[]> downloadAllFeedbackPdf(HttpSession session) {
        if (!hasRole(session, "SUPPORT_MANAGER")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            byte[] pdfBytes = feedbackPdfService.generateAllFeedbackPdf();
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "SpotOn_Complete_Feedback_History.pdf");
            headers.setContentLength(pdfBytes.length);
            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("All Feedback PDF Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}