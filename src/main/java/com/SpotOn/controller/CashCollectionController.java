package com.SpotOn.controller;

import com.SpotOn.model.Payment;
import com.SpotOn.service.PaymentService;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;

@Controller
@RequestMapping("/admin/cash-collection")
public class CashCollectionController {

    private static final Logger logger = LoggerFactory.getLogger(CashCollectionController.class);

    @Autowired
    private PaymentService paymentService;

    // Security check
    private boolean isCashCollectionManager(HttpSession session) {
        Boolean isAdmin = (Boolean) session.getAttribute("isAdmin");
        String role = (String) session.getAttribute("adminRole");
        return isAdmin != null && isAdmin && "CASH_COLLECTION_MANAGER".equals(role);
    }

    // Dashboard
    @GetMapping({"", "/dashboard"})
    public String dashboard(HttpSession session, Model model) {
        if (!isCashCollectionManager(session)) {
            return "redirect:/admin/login";
        }

        try {
            // Stats
            Long pendingCount = paymentService.countPendingPayments();
            Long todaysCashCount = paymentService.countTodaysCashPayments();
            BigDecimal todaysCashRevenue = paymentService.getTodaysCashRevenue();
            BigDecimal totalCashRevenue = paymentService.getTotalCashRevenue();

            model.addAttribute("pendingCount", pendingCount);
            model.addAttribute("todaysCashCount", todaysCashCount);
            model.addAttribute("todaysCashRevenue", todaysCashRevenue);
            model.addAttribute("totalCashRevenue", totalCashRevenue);

            // Recent cash payments today
            List<Payment> todaysCashPayments = paymentService.getTodaysCashPayments();
            model.addAttribute("todaysCashPayments", todaysCashPayments);

            // Pending payments awaiting cash collection
            List<Payment> pendingPayments = paymentService.getAllPendingPayments();
            model.addAttribute("pendingPayments", pendingPayments);

        } catch (Exception e) {
            logger.error("Error loading cash collection dashboard: {}", e.getMessage(), e);
            model.addAttribute("errorMessage", "Error loading dashboard data: " + e.getMessage());
        }

        return "admin/cash-collection/dashboard";
    }

    // Pending payments page (all unpaid)
    @GetMapping("/pending")
    public String pendingPayments(HttpSession session, Model model,
                                  @RequestParam(required = false) String search) {
        if (!isCashCollectionManager(session)) {
            return "redirect:/admin/login";
        }

        try {
            List<Payment> payments;
            if (search != null && !search.trim().isEmpty()) {
                payments = paymentService.searchPendingPayments(search);
                model.addAttribute("search", search);
            } else {
                payments = paymentService.getAllPendingPayments();
            }
            model.addAttribute("payments", payments);
            model.addAttribute("pendingCount", paymentService.countPendingPayments());
        } catch (Exception e) {
            logger.error("Error loading pending payments: {}", e.getMessage(), e);
            model.addAttribute("errorMessage", "Error loading pending payments: " + e.getMessage());
        }

        return "admin/cash-collection/pending";
    }

    // Cash history page (all cash payments)
    @GetMapping("/history")
    public String cashHistory(HttpSession session, Model model) {
        if (!isCashCollectionManager(session)) {
            return "redirect:/admin/login";
        }

        try {
            List<Payment> cashPayments = paymentService.getCashPayments();
            model.addAttribute("cashPayments", cashPayments);
            model.addAttribute("totalCashRevenue", paymentService.getTotalCashRevenue());
            model.addAttribute("todaysCashRevenue", paymentService.getTodaysCashRevenue());
            model.addAttribute("todaysCashCount", paymentService.countTodaysCashPayments());
        } catch (Exception e) {
            logger.error("Error loading cash history: {}", e.getMessage(), e);
            model.addAttribute("errorMessage", "Error loading cash history: " + e.getMessage());
        }

        return "admin/cash-collection/history";
    }

    // Mark payment as cash paid
    @PostMapping("/mark-paid/{paymentId}")
    public String markAsPaid(@PathVariable Long paymentId,
                             HttpSession session,
                             RedirectAttributes redirectAttributes) {
        if (!isCashCollectionManager(session)) {
            return "redirect:/admin/login";
        }

        try {
            String adminUsername = (String) session.getAttribute("adminUsername");
            Payment payment = paymentService.markAsCashPaid(paymentId, adminUsername);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Payment " + payment.getPaymentCode() + " marked as CASH PAID. Amount: LKR " + payment.getFinalAmount());
            logger.info("Cash payment marked as paid: {} by admin: {}", payment.getPaymentCode(), adminUsername);
        } catch (Exception e) {
            logger.error("Error marking payment {} as paid: {}", paymentId, e.getMessage(), e);
            redirectAttributes.addFlashAttribute("errorMessage", "Error: " + e.getMessage());
        }

        return "redirect:/admin/cash-collection/pending";
    }

    // Mark payment as unpaid (revert)
    @PostMapping("/mark-unpaid/{paymentId}")
    public String markAsUnpaid(@PathVariable Long paymentId,
                               HttpSession session,
                               RedirectAttributes redirectAttributes) {
        if (!isCashCollectionManager(session)) {
            return "redirect:/admin/login";
        }

        try {
            String adminUsername = (String) session.getAttribute("adminUsername");
            Payment payment = paymentService.markAsUnpaid(paymentId, adminUsername);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Payment " + payment.getPaymentCode() + " reverted to PENDING.");
            logger.info("Cash payment reverted to pending: {} by admin: {}", payment.getPaymentCode(), adminUsername);
        } catch (Exception e) {
            logger.error("Error reverting payment {} to unpaid: {}", paymentId, e.getMessage(), e);
            redirectAttributes.addFlashAttribute("errorMessage", "Error: " + e.getMessage());
        }

        return "redirect:/admin/cash-collection/history";
    }
}
