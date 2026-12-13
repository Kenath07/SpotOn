package com.SpotOn.controller;

import com.SpotOn.model.User;
import com.SpotOn.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Controller
public class AuthController {

    @Autowired
    private UserService userService;

    @GetMapping("/")
    public String index() {
        return "client/index"; 
    }

    @PostMapping("/api/register")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> registerUserApi(
            @RequestParam String username,
            @RequestParam String email,
            @RequestParam String password,
            @RequestParam String fullName,
            @RequestParam String phoneNumber) {
        
        Map<String, Object> response = new HashMap<>();
        System.out.println("📝 API Registration request received for username: " + username);
        
        try {
            // Validate inputs
            if (username == null || username.trim().length() < 3 || username.trim().length() > 50) {
                System.out.println("❌ Validation failed: Invalid username length");
                response.put("success", false);
                response.put("message", "Username must be between 3 and 50 characters");
                return ResponseEntity.badRequest().body(response);
            }
            
            if (email == null || !email.matches("^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$")) {
                System.out.println("❌ Validation failed: Invalid email format");
                response.put("success", false);
                response.put("message", "Please enter a valid email address");
                return ResponseEntity.badRequest().body(response);
            }
            
            if (password == null || password.length() < 6) {
                System.out.println("❌ Validation failed: Password too short");
                response.put("success", false);
                response.put("message", "Password must be at least 6 characters");
                return ResponseEntity.badRequest().body(response);
            }
            
            if (fullName == null || fullName.trim().length() < 2) {
                System.out.println("❌ Validation failed: Invalid full name");
                response.put("success", false);
                response.put("message", "Full name is required (minimum 2 characters)");
                return ResponseEntity.badRequest().body(response);
            }
            
            if (phoneNumber == null || !phoneNumber.matches("^[0-9]{10}$")) {
                System.out.println("❌ Validation failed: Invalid phone number format");
                response.put("success", false);
                response.put("message", "Phone number must be exactly 10 digits");
                return ResponseEntity.badRequest().body(response);
            }
            
            User user = new User(username.trim(), email.trim(), password, fullName.trim(), phoneNumber.trim());
            User registeredUser = userService.registerUser(user);
            
            System.out.println("✅ Registration successful for username: " + username);
            response.put("success", true);
            response.put("message", "Registration successful! Please login.");
            response.put("userId", registeredUser.getId());
            return ResponseEntity.ok(response);
            
        } catch (RuntimeException e) {
            System.out.println("❌ Registration error: " + e.getMessage());
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        } catch (Exception e) {
            System.out.println("❌ Unexpected error during registration: " + e.getMessage());
            response.put("success", false);
            response.put("message", "An unexpected error occurred. Please try again.");
            return ResponseEntity.badRequest().body(response);
        }
    }

    @PostMapping("/login")
    public String loginUser(@RequestParam String username,
            @RequestParam String password,
            HttpSession session,
            Model model) {

        System.out.println("🔑 Login request received for username: " + username);
        
        // Regular user login only
        Optional<User> user = userService.loginUser(username, password);

        if (user.isPresent()) {
            System.out.println("✅ Login successful, setting session attributes for: " + username);
            session.setAttribute("loggedInUser", user.get());
            session.setAttribute("userId", user.get().getId()); // Add this for API compatibility
            session.setAttribute("username", user.get().getUsername());
            session.setAttribute("isAdmin", false);
            return "redirect:/dashboard";
        } else {
            System.out.println("❌ Login failed for username: " + username);
            model.addAttribute("errorMessage", "Invalid username or password!");
            return "client/index";
        }
    }

    @GetMapping("/dashboard")
    public String dashboard(HttpSession session, Model model) {
        User loggedInUser = (User) session.getAttribute("loggedInUser");
        if (loggedInUser == null) {
            return "redirect:/";
        }
        model.addAttribute("user", loggedInUser);
        return "client/dashboard"; // Updated path for client-side
    }

    @GetMapping("/client/profile")
    public String profilePage(HttpSession session, Model model) {
        User loggedInUser = (User) session.getAttribute("loggedInUser");
        if (loggedInUser == null) {
            return "redirect:/";
        }
        model.addAttribute("user", loggedInUser);
        return "client/profile";
    }

    @GetMapping("/client/new-reservation")
    public String newReservationPage(HttpSession session, Model model) {
        User loggedInUser = (User) session.getAttribute("loggedInUser");
        if (loggedInUser == null) {
            return "redirect:/";
        }
        model.addAttribute("user", loggedInUser);
        return "client/new-reservation";
    }

    @GetMapping("/client/reservations")
    public String reservationsPage(HttpSession session, Model model) {
        User loggedInUser = (User) session.getAttribute("loggedInUser");
        if (loggedInUser == null) {
            return "redirect:/";
        }
        model.addAttribute("user", loggedInUser);
        return "client/reservations";
    }

    @GetMapping("/client/support")
    public String supportPage(HttpSession session, Model model) {
        User loggedInUser = (User) session.getAttribute("loggedInUser");
        if (loggedInUser == null) {
            return "redirect:/";
        }
        model.addAttribute("user", loggedInUser);
        return "client/support";
    }

    @GetMapping("/client/feedback")
    public String feedbackPage(HttpSession session, Model model) {
        User loggedInUser = (User) session.getAttribute("loggedInUser");
        if (loggedInUser == null) {
            return "redirect:/";
        }
        model.addAttribute("user", loggedInUser);
        return "client/feedback";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }
}
