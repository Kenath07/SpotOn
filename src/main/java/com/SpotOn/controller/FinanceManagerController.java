package com.SpotOn.controller;

import com.SpotOn.model.DiscountCoupon;
import com.SpotOn.model.LotPricing;
import com.SpotOn.model.ParkingLot;
import com.SpotOn.model.Payment;
import com.SpotOn.service.*;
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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/admin/finance-manager")
public class FinanceManagerController {

    @Autowired
    private ParkingLotService parkingLotService;

    @Autowired
    private LotPricingService lotPricingService;

    @Autowired
    private DiscountCouponService discountCouponService;

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private PaymentPdfService paymentPdfService;

    // Check if user is finance manager
    private boolean isFinanceManager(HttpSession session) {
        Boolean isAdmin = (Boolean) session.getAttribute("isAdmin");
        String role = (String) session.getAttribute("adminRole");
        return isAdmin != null && isAdmin && "FINANCE_MANAGER".equals(role);
    }

    @GetMapping("")
    public String showDashboard(HttpSession session, Model model) {
        if (!isFinanceManager(session)) {
            return "redirect:/admin/login";
        }

        List<ParkingLot> lots = parkingLotService.getAllParkingLots();
        List<LotPricing> pricings = lotPricingService.getAllPricings();
        List<DiscountCoupon> coupons = discountCouponService.getAllCoupons();

        model.addAttribute("totalLots", lots.size());
        model.addAttribute("totalPricings", pricings.size());
        model.addAttribute("activeCoupons", coupons.stream().filter(DiscountCoupon::isActive).count());
        
        // Add daily revenue for the dashboard
        try {
            BigDecimal dailyRevenue = paymentService.getDailyRevenue();
            model.addAttribute("dailyRevenue", dailyRevenue != null ? dailyRevenue : BigDecimal.ZERO);
        } catch (Exception e) {
            model.addAttribute("dailyRevenue", BigDecimal.ZERO);
        }
        
        model.addAttribute("recentPricings", pricings.stream().limit(5).toList());
        model.addAttribute("recentCoupons", coupons.stream().limit(5).toList());

        return "admin/finance-manager/dashboard";
    }

    // ===== PRICING MANAGEMENT =====
    @GetMapping("/pricing")
    public String viewPricing(HttpSession session, Model model) {
        if (!isFinanceManager(session)) {
            return "redirect:/admin/login";
        }

        model.addAttribute("lots", parkingLotService.getAllParkingLots());
        model.addAttribute("pricings", lotPricingService.getAllPricings());
        return "admin/finance-manager/pricing";
    }

    @GetMapping("/pricing/create")
    public String showCreatePricingForm(HttpSession session, Model model) {
        if (!isFinanceManager(session)) {
            return "redirect:/admin/login";
        }

        model.addAttribute("lotPricing", new LotPricing());
        model.addAttribute("lots", parkingLotService.getAllParkingLots());
        return "admin/finance-manager/create-pricing";
    }

    @PostMapping("/pricing/create")
    public String createPricing(@Valid @ModelAttribute LotPricing lotPricing,
            BindingResult bindingResult,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (!isFinanceManager(session)) {
            return "redirect:/admin/login";
        }

        if (bindingResult.hasErrors()) {
            model.addAttribute("lotPricing", lotPricing);
            model.addAttribute("lots", parkingLotService.getAllParkingLots());
            return "admin/finance-manager/create-pricing";
        }

        try {
            lotPricingService.createPricing(lotPricing);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Pricing created successfully for " + lotPricing.getParkingLot().getLotName()
                    + " (" + (lotPricing.isVipSection() ? "VIP" : "Regular") + " section)!");
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/admin/finance-manager/pricing/create";
        }

        return "redirect:/admin/finance-manager/pricing";
    }

    @GetMapping("/pricing/edit/{id}")
    public String showEditPricingForm(@PathVariable Long id,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (!isFinanceManager(session)) {
            return "redirect:/admin/login";
        }

        Optional<LotPricing> pricingOpt = lotPricingService.getPricingById(id);
        if (pricingOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Pricing not found!");
            return "redirect:/admin/finance-manager/pricing";
        }

        model.addAttribute("lotPricing", pricingOpt.get());
        model.addAttribute("lots", parkingLotService.getAllParkingLots());
        return "admin/finance-manager/edit-pricing";
    }

    @PostMapping("/pricing/update/{id}")
    public String updatePricing(@PathVariable Long id,
            @Valid @ModelAttribute LotPricing lotPricing,
            BindingResult bindingResult,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (!isFinanceManager(session)) {
            return "redirect:/admin/login";
        }

        if (bindingResult.hasErrors()) {
            model.addAttribute("lotPricing", lotPricing);
            model.addAttribute("lots", parkingLotService.getAllParkingLots());
            return "admin/finance-manager/edit-pricing";
        }

        try {
            lotPricingService.updatePricing(id, lotPricing);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Pricing updated successfully!");
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/admin/finance-manager/pricing/edit/" + id;
        }

        return "redirect:/admin/finance-manager/pricing";
    }

    @PostMapping("/pricing/delete/{id}")
    public String deletePricing(@PathVariable Long id,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        if (!isFinanceManager(session)) {
            return "redirect:/admin/login";
        }

        try {
            lotPricingService.deletePricing(id);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Pricing deleted successfully!");
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }

        return "redirect:/admin/finance-manager/pricing";
    }

    // ===== COUPON MANAGEMENT =====
    @GetMapping("/coupons")
    public String viewCoupons(HttpSession session, Model model) {
        if (!isFinanceManager(session)) {
            return "redirect:/admin/login";
        }

        model.addAttribute("coupons", discountCouponService.getAllCoupons());
        return "admin/finance-manager/coupons";
    }

    @GetMapping("/coupons/create")
    public String showCreateCouponForm(HttpSession session, Model model) {
        if (!isFinanceManager(session)) {
            return "redirect:/admin/login";
        }

        model.addAttribute("discountCoupon", new DiscountCoupon());
        return "admin/finance-manager/create-coupon";
    }

    @PostMapping("/coupons/create")
    public String createCoupon(@Valid @ModelAttribute DiscountCoupon discountCoupon,
            BindingResult bindingResult,
            @RequestParam(name = "sendEmailToUsers", defaultValue = "false") boolean sendEmailToUsers,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (!isFinanceManager(session)) {
            return "redirect:/admin/login";
        }

        if (bindingResult.hasErrors()) {
            model.addAttribute("discountCoupon", discountCoupon);
            return "admin/finance-manager/create-coupon";
        }

        try {
            if (sendEmailToUsers) {
                discountCouponService.createCouponWithNotification(discountCoupon, true);
                redirectAttributes.addFlashAttribute("successMessage",
                        "Discount coupon '" + discountCoupon.getCouponCode() + "' created successfully and notification emails sent to all users!");
            } else {
                discountCouponService.createCoupon(discountCoupon);
                redirectAttributes.addFlashAttribute("successMessage",
                        "Discount coupon '" + discountCoupon.getCouponCode() + "' created successfully!");
            }
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/admin/finance-manager/coupons/create";
        }

        return "redirect:/admin/finance-manager/coupons";
    }

    @GetMapping("/coupons/edit/{id}")
    public String showEditCouponForm(@PathVariable Long id,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (!isFinanceManager(session)) {
            return "redirect:/admin/login";
        }

        Optional<DiscountCoupon> couponOpt = discountCouponService.getCouponById(id);
        if (couponOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Coupon not found!");
            return "redirect:/admin/finance-manager/coupons";
        }

        model.addAttribute("discountCoupon", couponOpt.get());
        return "admin/finance-manager/edit-coupon";
    }

    @PostMapping("/coupons/update/{id}")
    public String updateCoupon(@PathVariable Long id,
            @Valid @ModelAttribute DiscountCoupon discountCoupon,
            BindingResult bindingResult,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (!isFinanceManager(session)) {
            return "redirect:/admin/login";
        }

        if (bindingResult.hasErrors()) {
            model.addAttribute("discountCoupon", discountCoupon);
            return "admin/finance-manager/edit-coupon";
        }

        try {
            discountCouponService.updateCoupon(id, discountCoupon);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Coupon updated successfully!");
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/admin/finance-manager/coupons/edit/" + id;
        }

        return "redirect:/admin/finance-manager/coupons";
    }

    @PostMapping("/coupons/delete/{id}")
    public String deleteCoupon(@PathVariable Long id,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        if (!isFinanceManager(session)) {
            return "redirect:/admin/login";
        }

        try {
            discountCouponService.deleteCoupon(id);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Coupon deleted successfully!");
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Cannot delete this coupon because it has been used in existing payments. " +
                    "This coupon has payment history that must be preserved for financial records. " +
                    "Consider deactivating the coupon instead of deleting it.");
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }

        return "redirect:/admin/finance-manager/coupons";
    }

    @PostMapping("/coupons/delete-used")
    public String deleteAllUsedCoupons(HttpSession session,
            RedirectAttributes redirectAttributes) {
        if (!isFinanceManager(session)) {
            return "redirect:/admin/login";
        }

        try {
            int deletedCount = discountCouponService.deleteAllUsedCoupons();
            if (deletedCount > 0) {
                redirectAttributes.addFlashAttribute("successMessage",
                        "Successfully deleted " + deletedCount + " used coupons!");
            } else {
                redirectAttributes.addFlashAttribute("infoMessage",
                        "No used coupons found to delete.");
            }
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Cannot delete some coupons because they are referenced in payment records. " +
                    "These coupons have financial transaction history that must be preserved. " +
                    "Only unused coupons can be safely deleted.");
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }

        return "redirect:/admin/finance-manager/coupons";
    }

    @PostMapping("/coupons/toggle-status/{id}")
    public String toggleCouponStatus(@PathVariable Long id,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        if (!isFinanceManager(session)) {
            return "redirect:/admin/login";
        }

        try {
            discountCouponService.toggleCouponStatus(id);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Coupon status updated successfully!");
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }

        return "redirect:/admin/finance-manager/coupons";
    }

    // ===== PAYMENT REPORTS =====
    @GetMapping("/reports")
    public String viewReports(HttpSession session, Model model) {
        if (!isFinanceManager(session)) {
            return "redirect:/admin/login";
        }

        try {
            // Get payment statistics with null checks
            model.addAttribute("totalRevenue", 
                paymentService.getTotalRevenue() != null ? paymentService.getTotalRevenue() : BigDecimal.ZERO);
            model.addAttribute("monthlyRevenue", 
                paymentService.getMonthlyRevenue(LocalDateTime.now()) != null ? 
                paymentService.getMonthlyRevenue(LocalDateTime.now()) : BigDecimal.ZERO);
            model.addAttribute("weeklyRevenue", 
                paymentService.getWeeklyRevenue() != null ? paymentService.getWeeklyRevenue() : BigDecimal.ZERO);
            model.addAttribute("dailyRevenue", 
                paymentService.getDailyRevenue() != null ? paymentService.getDailyRevenue() : BigDecimal.ZERO);
            
            // Loyalty revenue breakdown
            model.addAttribute("actualRevenue",
                paymentService.getTotalActualRevenue() != null ? paymentService.getTotalActualRevenue() : BigDecimal.ZERO);
            model.addAttribute("totalLoyaltyDiscount",
                paymentService.getTotalLoyaltyDiscount() != null ? paymentService.getTotalLoyaltyDiscount() : BigDecimal.ZERO);
            model.addAttribute("loyaltyPaymentCount",
                paymentService.getLoyaltyPaymentCount() != null ? paymentService.getLoyaltyPaymentCount() : 0L);
            
            // Get payment counts with null checks
            model.addAttribute("totalPayments", 
                paymentService.getTotalPaymentCount() != null ? paymentService.getTotalPaymentCount() : 0L);
            model.addAttribute("monthlyPayments", 
                paymentService.getMonthlyPaymentCount() != null ? paymentService.getMonthlyPaymentCount() : 0L);
            model.addAttribute("successfulPayments", 
                paymentService.getSuccessfulPaymentCount() != null ? paymentService.getSuccessfulPaymentCount() : 0L);
            model.addAttribute("failedPayments", 
                paymentService.getFailedPaymentCount() != null ? paymentService.getFailedPaymentCount() : 0L);
            
            // Get discount statistics with null checks
            model.addAttribute("totalDiscountUsage", 
                paymentService.getTotalDiscountUsage() != null ? paymentService.getTotalDiscountUsage() : BigDecimal.ZERO);
            model.addAttribute("totalDiscountAmount", 
                paymentService.getTotalDiscountAmount() != null ? paymentService.getTotalDiscountAmount() : BigDecimal.ZERO);
            
            // Get lists with null checks
            model.addAttribute("discountUsageByCode", 
                paymentService.getDiscountUsageByCode() != null ? paymentService.getDiscountUsageByCode() : java.util.Collections.emptyList());
            model.addAttribute("paymentMethodStats", 
                paymentService.getPaymentMethodStatistics() != null ? paymentService.getPaymentMethodStatistics() : java.util.Collections.emptyList());
            model.addAttribute("topSpenders", paymentService.getTopSpenders());
            model.addAttribute("recentPayments", 
                paymentService.getRecentPayments(20) != null ? paymentService.getRecentPayments(20) : java.util.Collections.emptyList());
            
        } catch (Exception e) {
            System.err.println("Error loading financial reports: " + e.getMessage());
            e.printStackTrace();
            
            // Set default values to prevent template errors
            model.addAttribute("totalRevenue", BigDecimal.ZERO);
            model.addAttribute("monthlyRevenue", BigDecimal.ZERO);
            model.addAttribute("weeklyRevenue", BigDecimal.ZERO);
            model.addAttribute("dailyRevenue", BigDecimal.ZERO);
            model.addAttribute("actualRevenue", BigDecimal.ZERO);
            model.addAttribute("totalLoyaltyDiscount", BigDecimal.ZERO);
            model.addAttribute("loyaltyPaymentCount", 0L);
            model.addAttribute("totalPayments", 0L);
            model.addAttribute("monthlyPayments", 0L);
            model.addAttribute("successfulPayments", 0L);
            model.addAttribute("failedPayments", 0L);
            model.addAttribute("totalDiscountUsage", BigDecimal.ZERO);
            model.addAttribute("totalDiscountAmount", BigDecimal.ZERO);
            model.addAttribute("discountUsageByCode", java.util.Collections.emptyList());
            model.addAttribute("paymentMethodStats", java.util.Collections.emptyList());
            model.addAttribute("topSpenders", java.util.Collections.emptyList());
            model.addAttribute("recentPayments", java.util.Collections.emptyList());
            
            model.addAttribute("errorMessage", "Error loading reports: " + e.getMessage() + ". Default values are shown.");
        }

        return "admin/finance-manager/reports";
    }

    @GetMapping("/reports/revenue-chart-data")
    public String getRevenueChartData(HttpSession session, 
                                    @RequestParam(defaultValue = "30") int days,
                                    Model model) {
        if (!isFinanceManager(session)) {
            return "redirect:/admin/login";
        }

        try {
            model.addAttribute("revenueData", paymentService.getDailyRevenueForPeriod(days));
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
        }

        return "admin/finance-manager/revenue-chart-data";
    }

    // ===== PAYMENT HISTORY PAGE =====

    @GetMapping("/payment-history")
    public String viewPaymentHistory(HttpSession session, Model model,
            @RequestParam(required = false) String filter,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status) {
        if (!isFinanceManager(session)) {
            return "redirect:/admin/login";
        }

        try {
            List<Payment> payments;
            String activeFilter = filter != null ? filter : "all";
            LocalDateTime filterStartDate = null;
            LocalDateTime filterEndDate = null;

            switch (activeFilter) {
                case "today":
                    payments = paymentService.getTodaysPayments();
                    filterStartDate = LocalDateTime.now().toLocalDate().atStartOfDay();
                    filterEndDate = LocalDateTime.now();
                    break;
                case "week":
                    payments = paymentService.getThisWeekPayments();
                    filterStartDate = LocalDateTime.now().toLocalDate().with(java.time.DayOfWeek.MONDAY).atStartOfDay();
                    filterEndDate = LocalDateTime.now();
                    break;
                case "month":
                    payments = paymentService.getThisMonthPayments();
                    filterStartDate = LocalDateTime.now().toLocalDate().withDayOfMonth(1).atStartOfDay();
                    filterEndDate = LocalDateTime.now();
                    break;
                case "custom":
                    if (startDate != null && endDate != null && !startDate.isEmpty() && !endDate.isEmpty()) {
                        filterStartDate = LocalDate.parse(startDate).atStartOfDay();
                        filterEndDate = LocalDate.parse(endDate).atTime(23, 59, 59);
                        payments = paymentService.getPaymentsByDateRange(filterStartDate, filterEndDate);
                    } else {
                        payments = paymentService.getAllPayments();
                        activeFilter = "all";
                    }
                    break;
                case "unpaid":
                    payments = paymentService.getUnpaidPayments();
                    break;
                default:
                    payments = paymentService.getAllPayments();
                    activeFilter = "all";
                    break;
            }

            // Apply search filter
            if (search != null && !search.trim().isEmpty()) {
                String searchLower = search.trim().toLowerCase();
                payments = payments.stream().filter(p -> {
                    boolean matches = false;
                    if (p.getPaymentCode() != null) matches = matches || p.getPaymentCode().toLowerCase().contains(searchLower);
                    if (p.getTransactionId() != null) matches = matches || p.getTransactionId().toLowerCase().contains(searchLower);
                    try {
                        if (p.getReservation() != null && p.getReservation().getReservationCode() != null)
                            matches = matches || p.getReservation().getReservationCode().toLowerCase().contains(searchLower);
                    } catch (Exception e) { /* lazy load fail - skip */ }
                    try {
                        if (p.getUser() != null && p.getUser().getFullName() != null)
                            matches = matches || p.getUser().getFullName().toLowerCase().contains(searchLower);
                        if (p.getUser() != null && p.getUser().getEmail() != null)
                            matches = matches || p.getUser().getEmail().toLowerCase().contains(searchLower);
                    } catch (Exception e) { /* lazy load fail - skip */ }
                    return matches;
                }).toList();
            }

            // Apply status filter
            if (status != null && !status.trim().isEmpty() && !status.equals("all")) {
                try {
                    Payment.PaymentStatus filterStatus = Payment.PaymentStatus.valueOf(status.toUpperCase());
                    payments = payments.stream()
                            .filter(p -> p.getPaymentStatus() == filterStatus)
                            .toList();
                } catch (IllegalArgumentException e) {
                    // Invalid status, ignore filter
                }
            }

            // Calculate summary stats
            BigDecimal totalRevenue = payments.stream()
                    .filter(p -> p.getPaymentStatus() == Payment.PaymentStatus.COMPLETED)
                    .map(Payment::getFinalAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            long totalCount = payments.size();
            long completedCount = payments.stream().filter(p -> p.getPaymentStatus() == Payment.PaymentStatus.COMPLETED).count();
            long pendingCount = payments.stream().filter(Payment::isPending).count();
            long failedCount = payments.stream().filter(p -> p.getPaymentStatus() == Payment.PaymentStatus.FAILED).count();

            BigDecimal totalDiscounts = payments.stream()
                    .filter(p -> p.getDiscountAmount() != null && p.getDiscountAmount().compareTo(BigDecimal.ZERO) > 0)
                    .map(Payment::getDiscountAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal pendingAmount = payments.stream()
                    .filter(Payment::isPending)
                    .map(Payment::getFinalAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            // Loyalty payment stats
            long loyaltyPaymentCount = payments.stream()
                    .filter(p -> p.getLoyaltyPointsUsed() != null && p.getLoyaltyPointsUsed() > 0)
                    .count();

            BigDecimal totalLoyaltyDiscount = payments.stream()
                    .filter(p -> p.getLoyaltyPointsDiscount() != null && p.getLoyaltyPointsDiscount().compareTo(BigDecimal.ZERO) > 0)
                    .map(Payment::getLoyaltyPointsDiscount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            // Actual revenue (excluding loyalty-only payments)
            BigDecimal actualRevenue = payments.stream()
                    .filter(p -> p.getPaymentStatus() == Payment.PaymentStatus.COMPLETED 
                            && p.getPaymentMethod() != Payment.PaymentMethod.LOYALTY_POINTS)
                    .map(Payment::getFinalAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            model.addAttribute("payments", payments);
            model.addAttribute("activeFilter", activeFilter);
            model.addAttribute("searchTerm", search);
            model.addAttribute("statusFilter", status);
            model.addAttribute("startDate", startDate);
            model.addAttribute("endDate", endDate);
            model.addAttribute("totalRevenue", totalRevenue);
            model.addAttribute("actualRevenue", actualRevenue);
            model.addAttribute("loyaltyPaymentCount", loyaltyPaymentCount);
            model.addAttribute("totalLoyaltyDiscount", totalLoyaltyDiscount);
            model.addAttribute("totalCount", totalCount);
            model.addAttribute("completedCount", completedCount);
            model.addAttribute("pendingCount", pendingCount);
            model.addAttribute("failedCount", failedCount);
            model.addAttribute("totalDiscounts", totalDiscounts);
            model.addAttribute("pendingAmount", pendingAmount);

        } catch (Exception e) {
            System.err.println("Error loading payment history: " + e.getMessage());
            e.printStackTrace();
            model.addAttribute("payments", java.util.Collections.emptyList());
            model.addAttribute("activeFilter", "all");
            model.addAttribute("totalRevenue", BigDecimal.ZERO);
            model.addAttribute("actualRevenue", BigDecimal.ZERO);
            model.addAttribute("loyaltyPaymentCount", 0L);
            model.addAttribute("totalLoyaltyDiscount", BigDecimal.ZERO);
            model.addAttribute("totalCount", 0L);
            model.addAttribute("completedCount", 0L);
            model.addAttribute("pendingCount", 0L);
            model.addAttribute("failedCount", 0L);
            model.addAttribute("totalDiscounts", BigDecimal.ZERO);
            model.addAttribute("pendingAmount", BigDecimal.ZERO);
            model.addAttribute("errorMessage", "Error loading payment history: " + e.getMessage());
        }

        return "admin/finance-manager/payment-history";
    }

    // ===== PAYMENT PDF DOWNLOAD ENDPOINTS =====

    @GetMapping("/payment-history/pdf/transaction/{id}")
    public ResponseEntity<byte[]> downloadTransactionPdf(@PathVariable Long id, HttpSession session) {
        if (!isFinanceManager(session)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            byte[] pdfBytes = paymentPdfService.generateSingleTransactionPdf(id);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "SpotOn_Transaction_" + id + "_Receipt.pdf");
            headers.setContentLength(pdfBytes.length);
            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("Transaction PDF Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/payment-history/pdf/daily")
    public ResponseEntity<byte[]> downloadDailyPaymentsPdf(HttpSession session) {
        if (!isFinanceManager(session)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            byte[] pdfBytes = paymentPdfService.generateDailyPaymentsPdf();
            String date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "SpotOn_Daily_Payments_" + date + ".pdf");
            headers.setContentLength(pdfBytes.length);
            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("Daily PDF Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/payment-history/pdf/weekly")
    public ResponseEntity<byte[]> downloadWeeklyPaymentsPdf(HttpSession session) {
        if (!isFinanceManager(session)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            byte[] pdfBytes = paymentPdfService.generateWeeklyPaymentsPdf();
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "SpotOn_Weekly_Payments_Report.pdf");
            headers.setContentLength(pdfBytes.length);
            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("Weekly PDF Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/payment-history/pdf/monthly")
    public ResponseEntity<byte[]> downloadMonthlyPaymentsPdf(HttpSession session) {
        if (!isFinanceManager(session)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            byte[] pdfBytes = paymentPdfService.generateMonthlyPaymentsPdf();
            String month = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "SpotOn_Monthly_Payments_" + month + ".pdf");
            headers.setContentLength(pdfBytes.length);
            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("Monthly PDF Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/payment-history/pdf/custom")
    public ResponseEntity<byte[]> downloadCustomDateRangePdf(
            @RequestParam String startDate,
            @RequestParam String endDate,
            HttpSession session) {
        if (!isFinanceManager(session)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            LocalDateTime start = LocalDate.parse(startDate).atStartOfDay();
            LocalDateTime end = LocalDate.parse(endDate).atTime(23, 59, 59);
            byte[] pdfBytes = paymentPdfService.generateCustomDateRangePaymentsPdf(start, end);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment",
                    "SpotOn_Payments_" + startDate + "_to_" + endDate + ".pdf");
            headers.setContentLength(pdfBytes.length);
            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("Custom PDF Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/payment-history/pdf/all")
    public ResponseEntity<byte[]> downloadAllPaymentsPdf(HttpSession session) {
        if (!isFinanceManager(session)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            byte[] pdfBytes = paymentPdfService.generateAllPaymentsPdf();
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "SpotOn_Complete_Payment_History.pdf");
            headers.setContentLength(pdfBytes.length);
            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("All Payments PDF Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}
