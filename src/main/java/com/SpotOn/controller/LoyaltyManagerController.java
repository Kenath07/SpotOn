package com.SpotOn.controller;

import com.SpotOn.service.LoyaltyManagerService;
import com.SpotOn.service.LoyaltyPdfService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/admin/loyalty-manager")
public class LoyaltyManagerController {
    
    @Autowired
    private LoyaltyManagerService loyaltyManagerService;
    
    @Autowired
    private LoyaltyPdfService loyaltyPdfService;
    
    // Helper method to check if user has loyalty manager role
    private boolean hasLoyaltyManagerRole(HttpSession session) {
        Boolean isAdmin = (Boolean) session.getAttribute("isAdmin");
        String userRole = (String) session.getAttribute("adminRole");
        return isAdmin != null && isAdmin && "LOYALTY_MANAGER".equals(userRole);
    }
    
    /**
     * Loyalty Manager Dashboard
     */
    @GetMapping("/dashboard-page")
    public String dashboard(HttpSession session, Model model) {
        if (!hasLoyaltyManagerRole(session)) {
            return "redirect:/admin/login";
        }
        model.addAttribute("adminUsername", session.getAttribute("adminUsername"));
        
        // Add dashboard statistics
        Map<String, Object> stats = loyaltyManagerService.getDashboardStats();
        model.addAttribute("stats", stats);
        
        return "admin/loyalty-manager/dashboard";
    }
    
    /**
     * Top Bookers page
     */
    @GetMapping("/top-bookers")
    public String topBookers(HttpSession session, Model model, 
            @RequestParam(value = "period", defaultValue = "monthly") String period,
            @RequestParam(required = false) String search) {
        if (!hasLoyaltyManagerRole(session)) {
            return "redirect:/admin/login";
        }
        
        List<Map<String, Object>> topBookers;
        if (search != null && !search.trim().isEmpty()) {
            topBookers = loyaltyManagerService.searchTopBookers(period, 100, search.trim());
        } else {
            topBookers = loyaltyManagerService.getTopBookers(period, 100);
        }
        model.addAttribute("topBookers", topBookers);
        model.addAttribute("currentPeriod", period);
        model.addAttribute("search", search);
        model.addAttribute("adminUsername", session.getAttribute("adminUsername"));
        return "admin/loyalty-manager/top-bookers";
    }
    
    /**
     * Points Tracking page
     */
    @GetMapping("/points-tracking")
    public String pointsTracking(HttpSession session, Model model,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String reason) {
        if (!hasLoyaltyManagerRole(session)) {
            return "redirect:/admin/login";
        }
        
        System.out.println("DEBUG: pointsTracking called with search=" + search + ", reason=" + reason);
        
        List<Map<String, Object>> pointsHistory;
        if (search != null && !search.trim().isEmpty()) {
            System.out.println("DEBUG: Calling searchLoyaltyPointsHistory with: " + search);
            pointsHistory = loyaltyManagerService.searchLoyaltyPointsHistory(search.trim());
        } else if (reason != null && !reason.isEmpty()) {
            System.out.println("DEBUG: Calling getLoyaltyPointsHistoryByReason with: " + reason);
            pointsHistory = loyaltyManagerService.getLoyaltyPointsHistoryByReason(reason);
        } else {
            System.out.println("DEBUG: Calling getAllLoyaltyPointsHistory");
            pointsHistory = loyaltyManagerService.getAllLoyaltyPointsHistory();
        }
        
        System.out.println("DEBUG: pointsHistory size = " + pointsHistory.size());
        model.addAttribute("pointsHistory", pointsHistory);
        model.addAttribute("search", search);
        model.addAttribute("selectedReason", reason);
        model.addAttribute("adminUsername", session.getAttribute("adminUsername"));
        return "admin/loyalty-manager/points-tracking";
    }
    
    /**
     * API: Get top bookers for a period
     */
    @GetMapping("/api/top-bookers")
    @ResponseBody
    public ResponseEntity<List<Map<String, Object>>> getTopBookers(HttpSession session,
            @RequestParam(value = "period", defaultValue = "monthly") String period,
            @RequestParam(value = "limit", defaultValue = "100") int limit) {
        
        if (!hasLoyaltyManagerRole(session)) {
            return ResponseEntity.status(401).build();
        }
        
        List<Map<String, Object>> topBookers = loyaltyManagerService.getTopBookers(period, limit);
        return ResponseEntity.ok(topBookers);
    }
    
    /**
     * API: Award free points to a user
     */
    @PostMapping("/api/award-points")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> awardPoints(HttpSession session,
            @RequestParam Long userId,
            @RequestParam Long points,
            @RequestParam(required = false) String reason) {

        if (!hasLoyaltyManagerRole(session)) {
            return ResponseEntity.status(401).body(Map.of("success", false, "message", "Unauthorized"));
        }

        Map<String, Object> response = new HashMap<>();
        try {
            // Validate userId
            if (userId == null || userId <= 0) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "Invalid user ID: " + userId
                ));
            }

            loyaltyManagerService.awardFreePoints(userId, points, reason);
            response.put("success", true);
            response.put("message", "Points awarded successfully!");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
    
    /**
     * API: Get user loyalty information
     */
    @GetMapping("/api/user-loyalty/{userId}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getUserLoyaltyInfo(HttpSession session,
            @PathVariable Long userId) {
        
        if (!hasLoyaltyManagerRole(session)) {
            return ResponseEntity.status(401).build();
        }
        
        Map<String, Object> userInfo = loyaltyManagerService.getUserLoyaltyInfo(userId);
        return ResponseEntity.ok(userInfo);
    }

    // ===== TOP BOOKERS PDF DOWNLOAD ENDPOINTS =====

    @GetMapping("/top-bookers/pdf/daily")
    public ResponseEntity<byte[]> downloadDailyTopBookersPdf(HttpSession session) {
        if (!hasLoyaltyManagerRole(session)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            byte[] pdfBytes = loyaltyPdfService.generateTopBookersPdf("daily", 100);
            String date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "SpotOn_Daily_Top_Bookers_" + date + ".pdf");
            headers.setContentLength(pdfBytes.length);
            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("Daily Top Bookers PDF Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/top-bookers/pdf/weekly")
    public ResponseEntity<byte[]> downloadWeeklyTopBookersPdf(HttpSession session) {
        if (!hasLoyaltyManagerRole(session)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            byte[] pdfBytes = loyaltyPdfService.generateTopBookersPdf("weekly", 100);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "SpotOn_Weekly_Top_Bookers_Report.pdf");
            headers.setContentLength(pdfBytes.length);
            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("Weekly Top Bookers PDF Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/top-bookers/pdf/monthly")
    public ResponseEntity<byte[]> downloadMonthlyTopBookersPdf(HttpSession session) {
        if (!hasLoyaltyManagerRole(session)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            byte[] pdfBytes = loyaltyPdfService.generateTopBookersPdf("monthly", 100);
            String month = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "SpotOn_Monthly_Top_Bookers_" + month + ".pdf");
            headers.setContentLength(pdfBytes.length);
            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("Monthly Top Bookers PDF Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/top-bookers/pdf/yearly")
    public ResponseEntity<byte[]> downloadYearlyTopBookersPdf(HttpSession session) {
        if (!hasLoyaltyManagerRole(session)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            byte[] pdfBytes = loyaltyPdfService.generateTopBookersPdf("yearly", 100);
            String year = String.valueOf(LocalDate.now().getYear());
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "SpotOn_Yearly_Top_Bookers_" + year + ".pdf");
            headers.setContentLength(pdfBytes.length);
            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("Yearly Top Bookers PDF Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/top-bookers/pdf/all")
    public ResponseEntity<byte[]> downloadAllTopBookersPdf(HttpSession session) {
        if (!hasLoyaltyManagerRole(session)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            byte[] pdfBytes = loyaltyPdfService.generateTopBookersPdf("all", 100);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "SpotOn_All_Time_Top_Bookers.pdf");
            headers.setContentLength(pdfBytes.length);
            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("All Top Bookers PDF Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    // ===== POINTS TRACKING PDF DOWNLOAD ENDPOINTS =====

    @GetMapping("/points-tracking/pdf/daily")
    public ResponseEntity<byte[]> downloadDailyPointsPdf(HttpSession session) {
        if (!hasLoyaltyManagerRole(session)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            byte[] pdfBytes = loyaltyPdfService.generateDailyPointsPdf();
            String date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "SpotOn_Daily_Points_" + date + ".pdf");
            headers.setContentLength(pdfBytes.length);
            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("Daily Points PDF Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/points-tracking/pdf/weekly")
    public ResponseEntity<byte[]> downloadWeeklyPointsPdf(HttpSession session) {
        if (!hasLoyaltyManagerRole(session)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            byte[] pdfBytes = loyaltyPdfService.generateWeeklyPointsPdf();
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "SpotOn_Weekly_Points_Report.pdf");
            headers.setContentLength(pdfBytes.length);
            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("Weekly Points PDF Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/points-tracking/pdf/monthly")
    public ResponseEntity<byte[]> downloadMonthlyPointsPdf(HttpSession session) {
        if (!hasLoyaltyManagerRole(session)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            byte[] pdfBytes = loyaltyPdfService.generateMonthlyPointsPdf();
            String month = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "SpotOn_Monthly_Points_" + month + ".pdf");
            headers.setContentLength(pdfBytes.length);
            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("Monthly Points PDF Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/points-tracking/pdf/custom")
    public ResponseEntity<byte[]> downloadCustomDateRangePointsPdf(
            @RequestParam String startDate,
            @RequestParam String endDate,
            HttpSession session) {
        if (!hasLoyaltyManagerRole(session)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            LocalDateTime start = LocalDate.parse(startDate).atStartOfDay();
            LocalDateTime end = LocalDate.parse(endDate).atTime(23, 59, 59);
            byte[] pdfBytes = loyaltyPdfService.generateCustomDateRangePointsPdf(start, end);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment",
                    "SpotOn_Points_" + startDate + "_to_" + endDate + ".pdf");
            headers.setContentLength(pdfBytes.length);
            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("Custom Points PDF Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/points-tracking/pdf/user/{userId}")
    public ResponseEntity<byte[]> downloadSingleUserPointsPdf(@PathVariable Long userId, HttpSession session) {
        if (!hasLoyaltyManagerRole(session)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            byte[] pdfBytes = loyaltyPdfService.generateSingleUserPointsPdf(userId);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "SpotOn_User_" + userId + "_Loyalty_Points.pdf");
            headers.setContentLength(pdfBytes.length);
            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("Single User Points PDF Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/points-tracking/pdf/all")
    public ResponseEntity<byte[]> downloadAllPointsPdf(HttpSession session) {
        if (!hasLoyaltyManagerRole(session)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            byte[] pdfBytes = loyaltyPdfService.generateAllPointsPdf();
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "SpotOn_Complete_Points_History.pdf");
            headers.setContentLength(pdfBytes.length);
            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("All Points PDF Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    // ===== LOYALTY POINTS MANAGEMENT API =====

    /**
     * API: Update loyalty points
     */
    @PostMapping("/api/points/update/{pointsId}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> updateLoyaltyPoints(HttpSession session,
            @PathVariable Long pointsId,
            @RequestParam Long totalPoints,
            @RequestParam Long usedPoints) {
        
        if (!hasLoyaltyManagerRole(session)) {
            return ResponseEntity.status(401).body(Map.of("success", false, "message", "Unauthorized"));
        }
        
        Map<String, Object> response = new HashMap<>();
        try {
            loyaltyManagerService.updateLoyaltyPoints(pointsId, totalPoints, usedPoints);
            response.put("success", true);
            response.put("message", "Loyalty points updated successfully!");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * API: Delete loyalty points
     */
    @PostMapping("/api/points/delete/{pointsId}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> deleteLoyaltyPoints(HttpSession session,
            @PathVariable Long pointsId) {
        
        if (!hasLoyaltyManagerRole(session)) {
            return ResponseEntity.status(401).body(Map.of("success", false, "message", "Unauthorized"));
        }
        
        Map<String, Object> response = new HashMap<>();
        try {
            loyaltyManagerService.deleteLoyaltyPoints(pointsId);
            response.put("success", true);
            response.put("message", "Loyalty points deleted successfully!");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
}
