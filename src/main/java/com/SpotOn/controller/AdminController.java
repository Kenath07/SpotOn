package com.SpotOn.controller;

import com.SpotOn.model.User;
import com.SpotOn.service.AdminService;
import com.SpotOn.service.ReservationService;
import com.SpotOn.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Optional;
import java.util.Set;

@Controller
@RequestMapping("/admin")
public class AdminController {

    @Autowired
    private AdminService adminService;

    @Autowired
    private UserService userService;

    @Autowired
    private ReservationService reservationService;

    // Manager roles that can use the admin login page
    private static final Set<String> MANAGER_ROLES = Set.of(
            "LOT_MANAGER",
            "SLOT_MANAGER",
            "RESERVATION_MANAGER",
            "FINANCE_MANAGER",
            "SUPPORT_MANAGER",
            "VEHICLE_MANAGER",
            "LOYALTY_MANAGER",
            "CASH_COLLECTION_MANAGER");

    /**
     * Check the login against the users table. The account must have a manager
     * role and the password must match the stored BCrypt hash.
     */
    private Optional<User> authenticateManager(String username, String password) {
        return userService.loginUser(username, password)
                .filter(user -> user.getRole() != null && MANAGER_ROLES.contains(user.getRole()));
    }

    @GetMapping("/login")
    public String adminLogin() {
        return "admin/login";
    }

    @PostMapping("/authenticate")
    public String authenticateAdmin(@RequestParam String username,
            @RequestParam String password,
            HttpSession session,
            Model model) {
        Optional<User> manager = authenticateManager(username, password);

        if (manager.isPresent()) {
            String role = manager.get().getRole();
            session.setAttribute("isAdmin", true);
            session.setAttribute("adminRole", role);
            session.setAttribute("adminUsername", manager.get().getUsername());
            session.setAttribute("adminUserId", manager.get().getId());

            // Redirect to appropriate dashboard based on role
            return switch (role) {
                case "LOT_MANAGER" ->
                    "redirect:/admin/lot-manager/dashboard";
                case "SLOT_MANAGER" ->
                    "redirect:/admin/slot-manager/dashboard";
                case "RESERVATION_MANAGER" ->
                    "redirect:/admin/reservation-manager/dashboard";
                case "FINANCE_MANAGER" ->
                    "redirect:/admin/finance-manager/dashboard";
                case "SUPPORT_MANAGER" ->
                    "redirect:/admin/support-manager/dashboard";
                case "VEHICLE_MANAGER" ->
                    "redirect:/admin/vehicle-manager/dashboard";
                case "LOYALTY_MANAGER" ->
                    "redirect:/admin/loyalty-manager/dashboard";
                case "CASH_COLLECTION_MANAGER" ->
                    "redirect:/admin/cash-collection/dashboard";
                default ->
                    "redirect:/admin/login?error=role";
            };
        }

        model.addAttribute("error", "Invalid username or password");
        return "admin/login";
    }

    // Helper method to check admin role
    private boolean hasRole(HttpSession session, String requiredRole) {
        Boolean isAdmin = (Boolean) session.getAttribute("isAdmin");
        String userRole = (String) session.getAttribute("adminRole");
        return isAdmin != null && isAdmin && requiredRole.equals(userRole);
    }

    // Lot Manager Dashboard
    @GetMapping("/lot-manager/dashboard")
    public String lotManagerDashboard(HttpSession session, Model model) {
        if (!hasRole(session, "LOT_MANAGER")) {
            return "redirect:/admin/login";
        }
        // Redirect to the dedicated controller
        return "redirect:/admin/lot-manager";
    }

    // Reservation Manager Dashboard
    @GetMapping("/reservation-manager/dashboard")
    public String reservationManagerDashboard(HttpSession session, Model model) {
        if (!hasRole(session, "RESERVATION_MANAGER")) {
            return "redirect:/admin/login";
        }
        return "admin/reservation-manager/dashboard";
    }

    // Reservation Manager - Book for Client
    @GetMapping("/reservation-manager/reservations")
    public String reservationManagerBooking(HttpSession session, Model model) {
        if (!hasRole(session, "RESERVATION_MANAGER")) {
            return "redirect:/admin/login";
        }
        return "admin/reservation-manager/reservations";
    }

    // Reservation Manager - Manage Reservations
    @GetMapping("/reservation-manager/manage")
    public String reservationManagerManage(HttpSession session, Model model) {
        if (!hasRole(session, "RESERVATION_MANAGER")) {
            return "redirect:/admin/login";
        }
        return "admin/reservation-manager/manage";
    }

    // Default reservation manager route
    @GetMapping("/reservation-manager")
    public String reservationManager(HttpSession session) {
        if (!hasRole(session, "RESERVATION_MANAGER")) {
            return "redirect:/admin/login";
        }
        return "redirect:/admin/reservation-manager/dashboard";
    }

    // Finance Manager Dashboard
    @GetMapping("/finance-manager/dashboard")
    public String financeManagerDashboard(HttpSession session, Model model) {
        if (!hasRole(session, "FINANCE_MANAGER")) {
            return "redirect:/admin/login";
        }
        // Redirect to the FinanceManagerController which populates the data
        return "redirect:/admin/finance-manager";
    }

    // Vehicle Manager dashboard is served by VehicleManagerController

    // Loyalty Manager Dashboard
    @GetMapping("/loyalty-manager/dashboard")
    public String loyaltyManagerDashboard(HttpSession session, Model model) {
        if (!hasRole(session, "LOYALTY_MANAGER")) {
            return "redirect:/admin/login";
        }
        return "redirect:/admin/loyalty-manager";
    }

    // Default loyalty manager route
    @GetMapping("/loyalty-manager")
    public String loyaltyManager(HttpSession session) {
        if (!hasRole(session, "LOYALTY_MANAGER")) {
            return "redirect:/admin/login";
        }
        return "redirect:/admin/loyalty-manager/dashboard-page";
    }

    @GetMapping("/logout")
    public String adminLogout(HttpSession session) {

        session.invalidate();
        return "redirect:/admin/login";

    }

    // Manual cleanup endpoint for stuck blocked slots
    @PostMapping("/cleanup-expired-blocks")
    public ResponseEntity<String> cleanupExpiredBlocks(HttpSession session) {
        // Check if user has admin access
        if (session.getAttribute("adminRole") == null) {
            return ResponseEntity.status(401).body("Unauthorized");
        }
        
        try {
            reservationService.manuallyUnblockExpiredSlots();
            return ResponseEntity.ok("Expired blocks cleaned up successfully");
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error cleaning up expired blocks: " + e.getMessage());
        }
    }

}
