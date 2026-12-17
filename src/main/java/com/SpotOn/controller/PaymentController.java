package com.SpotOn.controller;

import com.SpotOn.dto.ReservationDTO;
import com.SpotOn.dto.PayHerePaymentRequestDTO;
import com.SpotOn.model.DiscountCoupon;
import com.SpotOn.model.Payment;
import com.SpotOn.model.Payment.PaymentMethod;
import com.SpotOn.model.Payment.PaymentStatus;
import com.SpotOn.model.User;
import com.SpotOn.service.PaymentPdfService;
import com.SpotOn.service.PaymentService;
import com.SpotOn.service.PayHereService;
import com.SpotOn.service.ReservationService;
import com.SpotOn.service.DiscountCouponService;
import com.SpotOn.service.UserService;
import com.SpotOn.service.EmailService;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Controller
@RequestMapping("/payment")
public class PaymentController {

    private static final Logger logger = LoggerFactory.getLogger(PaymentController.class);

    @Autowired
    private PaymentService paymentService;
    
    @Autowired
    private PayHereService payHereService;
    
    @Autowired
    private ReservationService reservationService;
    
    @Autowired
    private DiscountCouponService discountCouponService;
    
    @Autowired
    private EmailService emailService;

    @Autowired
    private UserService userService;

    @Autowired
    private PaymentPdfService paymentPdfService;

    @Value("${payhere.return.url}")
    private String payHereReturnUrl;

    @Value("${payhere.cancel.url}")
    private String payHereCancelUrl;

    @Value("${payhere.notify.url}")
    private String payHereNotifyUrl;

    // Show checkout page
    @GetMapping("/checkout/{reservationId}")
    public String showCheckout(@PathVariable Long reservationId, HttpSession session, Model model) {
        try {
            Long userId = (Long) session.getAttribute("userId");
            if (userId == null) {
                return "redirect:/auth/login";
            }

            // Get reservation details
            ReservationDTO reservation = reservationService.getReservationById(reservationId);
            if (reservation == null) {
                return "redirect:/client/reservations?error=Reservation not found";
            }

            // Verify user owns this reservation
            if (!reservation.getUserId().equals(userId)) {
                return "redirect:/client/reservations?error=Access denied";
            }

            // Get or create payment
            Payment payment = paymentService.getPaymentByReservationId(reservationId)
                    .orElseGet(() -> paymentService.createPaymentForReservation(reservationId, userId));

            // Add data to model (the page header shows the logged-in user)
            User user = (User) session.getAttribute("loggedInUser");
            if (user == null) {
                user = userService.findById(userId).orElse(null);
            }
            model.addAttribute("user", user);
            model.addAttribute("reservation", reservation);
            model.addAttribute("payment", payment);
            model.addAttribute("paymentMethods", PaymentMethod.values());

            return "client/checkout";

        } catch (Exception e) {
            logger.error("Error showing checkout page for reservation {}: {}", reservationId, e.getMessage(), e);
            return "redirect:/client/reservations?error=Failed to load checkout page";
        }
    }

    // Process payment
    @PostMapping("/process")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> processPayment(
            @RequestParam Long paymentId,
            @RequestParam String paymentMethod,
            @RequestParam(required = false) String discountCode,
            @RequestParam(required = false) Long loyaltyPointsUsed,
            HttpSession session) {
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            Long userId = (Long) session.getAttribute("userId");
            if (userId == null) {
                response.put("success", false);
                response.put("message", "User not logged in");
                return ResponseEntity.badRequest().body(response);
            }

            // Verify the logged-in user owns this payment
            Payment payment = paymentService.getPaymentById(paymentId);
            if (payment.getUser() == null || !payment.getUser().getId().equals(userId)) {
                response.put("success", false);
                response.put("message", "Access denied");
                return ResponseEntity.badRequest().body(response);
            }

            // Validate payment method
            PaymentMethod method;
            try {
                method = PaymentMethod.valueOf(paymentMethod.toUpperCase());
            } catch (IllegalArgumentException e) {
                response.put("success", false);
                response.put("message", "Invalid payment method");
                return ResponseEntity.badRequest().body(response);
            }

            // Process payment with loyalty points
            Payment processedPayment = paymentService.processPayment(paymentId, method, discountCode, loyaltyPointsUsed);
            
            response.put("success", true);
            response.put("paymentId", processedPayment.getId());
            response.put("transactionId", processedPayment.getTransactionId());
            response.put("paymentStatus", processedPayment.getPaymentStatus().toString());
            response.put("finalAmount", processedPayment.getFinalAmount());
            
            if (processedPayment.getPaymentStatus() == PaymentStatus.COMPLETED) {
                response.put("message", "Payment completed successfully!");
                response.put("redirectUrl", "/payment/success/" + processedPayment.getId());
            } else {
                response.put("message", "Payment failed. Please try again.");
                response.put("redirectUrl", "/payment/failure/" + processedPayment.getId());
            }

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error processing payment: {}", e.getMessage(), e);
            response.put("success", false);
            response.put("message", "Payment processing failed: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    // Validate discount code
    @PostMapping("/validate-discount")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> validateDiscount(
            @RequestBody Map<String, Object> request) {
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            String discountCode = (String) request.get("discountCode");
            BigDecimal amount = new BigDecimal(request.get("amount").toString());

            boolean isValid = paymentService.validateDiscountCode(discountCode, amount);
            response.put("valid", isValid);
            
            if (isValid) {
                BigDecimal discountAmount = paymentService.calculateDiscountAmount(discountCode, amount);
                BigDecimal finalAmount = amount.subtract(discountAmount);
                
                response.put("discountAmount", discountAmount);
                response.put("finalAmount", finalAmount);
                response.put("message", "Discount code applied successfully!");
            } else {
                response.put("message", "Invalid or expired discount code");
            }

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error validating discount code: {}", e.getMessage(), e);
            response.put("valid", false);
            response.put("message", "Error validating discount code");
            return ResponseEntity.badRequest().body(response);
        }
    }

    @GetMapping("/success/{paymentId}")
    public String paymentSuccess(@PathVariable Long paymentId, Model model, HttpSession session) {
        try {
            Long userId = (Long) session.getAttribute("userId");
            if (userId == null) {
                return "redirect:/auth/login";
            }

            Payment payment = paymentService.getPaymentById(paymentId);
            
            // Verify user owns this payment
            if (!payment.getUser().getId().equals(userId)) {
                return "redirect:/client/reservations?error=Access denied";
            }

            model.addAttribute("payment", payment);
            model.addAttribute("reservation", payment.getReservation());

            return "client/payment-success";

        } catch (Exception e) {
            logger.error("Error showing payment success page: {}", e.getMessage(), e);
            return "redirect:/client/reservations?error=Failed to load payment details";
        }
    }

    // Download a PDF receipt for a paid reservation
    @GetMapping("/receipt/{id}")
    public ResponseEntity<byte[]> downloadReceipt(@PathVariable Long id, HttpSession session) {
        try {
            Long userId = (Long) session.getAttribute("userId");
            if (userId == null) {
                return ResponseEntity.status(401).build();
            }

            // The link may carry a payment id or a reservation id.
            Payment payment = null;
            try {
                payment = paymentService.getPaymentById(id);
            } catch (Exception notAPayment) {
                payment = null;
            }
            if (payment == null) {
                payment = paymentService.getPaymentByReservationId(id).orElse(null);
            }

            if (payment == null || !payment.getUser().getId().equals(userId)) {
                return ResponseEntity.notFound().build();
            }

            byte[] pdf = paymentPdfService.generateSingleTransactionPdf(payment.getId());

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename=SpotOn-receipt-" + payment.getPaymentCode() + ".pdf")
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(pdf);

        } catch (Exception e) {
            logger.error("Error generating receipt for id {}: {}", id, e.getMessage(), e);
            return ResponseEntity.internalServerError().build();
        }
    }

    // Payment failure page
    @GetMapping("/failure/{paymentId}")
    public String paymentFailure(@PathVariable Long paymentId, Model model, HttpSession session) {
        try {
            Long userId = (Long) session.getAttribute("userId");
            if (userId == null) {
                return "redirect:/auth/login";
            }

            Payment payment = paymentService.getPaymentById(paymentId);
            
            // Verify user owns this payment
            if (!payment.getUser().getId().equals(userId)) {
                return "redirect:/client/reservations?error=Access denied";
            }

            model.addAttribute("payment", payment);
            model.addAttribute("reservation", payment.getReservation());

            return "client/payment-failure";

        } catch (Exception e) {
            logger.error("Error showing payment failure page: {}", e.getMessage(), e);
            return "redirect:/client/reservations?error=Failed to load payment details";
        }
    }

    // Get payment details (API)
    @GetMapping("/api/details/{paymentId}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getPaymentDetails(@PathVariable Long paymentId, HttpSession session) {
        try {
            Long userId = (Long) session.getAttribute("userId");
            if (userId == null) {
                return ResponseEntity.badRequest().body(Map.of("error", "User not logged in"));
            }

            Payment payment = paymentService.getPaymentById(paymentId);
            
            // Verify user owns this payment
            if (!payment.getUser().getId().equals(userId)) {
                return ResponseEntity.badRequest().body(Map.of("error", "Access denied"));
            }

            Map<String, Object> response = new HashMap<>();
            response.put("id", payment.getId());
            response.put("paymentCode", payment.getPaymentCode());
            response.put("totalAmount", payment.getTotalAmount());
            response.put("discountAmount", payment.getDiscountAmount());
            response.put("finalAmount", payment.getFinalAmount());
            response.put("paymentStatus", payment.getPaymentStatus().toString());
            response.put("paymentMethod", payment.getPaymentMethod().toString());
            response.put("transactionId", payment.getTransactionId());
            response.put("createdAt", payment.getCreatedAt());
            response.put("paymentProcessedAt", payment.getPaymentProcessedAt());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error getting payment details: {}", e.getMessage(), e);
            return ResponseEntity.badRequest().body(Map.of("error", "Failed to get payment details"));
        }
    }

    // Get user payments (API)
    @GetMapping("/api/user-payments")
    @ResponseBody
    public ResponseEntity<List<Map<String, Object>>> getUserPayments(HttpSession session) {
        try {
            Long userId = (Long) session.getAttribute("userId");
            if (userId == null) {
                return ResponseEntity.badRequest().build();
            }

            // Return plain maps. The entity graph has lazy relations, and
            // serializing it directly fails with a Jackson proxy error.
            List<Map<String, Object>> payments = paymentService.getPaymentsByUserId(userId).stream()
                    .map(p -> {
                        Map<String, Object> item = new HashMap<>();
                        item.put("id", p.getId());
                        item.put("paymentCode", p.getPaymentCode());
                        item.put("totalAmount", p.getTotalAmount());
                        item.put("discountAmount", p.getDiscountAmount());
                        item.put("finalAmount", p.getFinalAmount());
                        item.put("paymentStatus", p.getPaymentStatus() != null ? p.getPaymentStatus().name() : null);
                        item.put("paymentMethod", p.getPaymentMethod() != null ? p.getPaymentMethod().name() : null);
                        item.put("transactionId", p.getTransactionId());
                        item.put("createdAt", p.getCreatedAt());
                        item.put("paymentProcessedAt", p.getPaymentProcessedAt());
                        Map<String, Object> resItem = new HashMap<>();
                        resItem.put("id", p.getReservation().getId());
                        resItem.put("reservationCode", p.getReservation().getReservationCode());
                        resItem.put("startTime", p.getReservation().getStartTime());
                        resItem.put("estimatedCost", p.getReservation().getEstimatedCost());
                        item.put("reservation", resItem);
                        return item;
                    })
                    .toList();
            return ResponseEntity.ok(payments);

        } catch (Exception e) {
            logger.error("Error getting user payments: {}", e.getMessage(), e);
            return ResponseEntity.badRequest().build();
        }
    }

    // Retry payment
    @PostMapping("/retry/{paymentId}")
    public String retryPayment(@PathVariable Long paymentId, 
                              @RequestParam String paymentMethod,
                              @RequestParam(required = false) String discountCode,
                              HttpSession session, 
                              RedirectAttributes redirectAttributes) {
        try {
            Long userId = (Long) session.getAttribute("userId");
            if (userId == null) {
                return "redirect:/auth/login";
            }

            // Verify the logged-in user owns this payment
            Payment payment = paymentService.getPaymentById(paymentId);
            if (payment.getUser() == null || !payment.getUser().getId().equals(userId)) {
                return "redirect:/client/reservations?error=Access denied";
            }

            PaymentMethod method = PaymentMethod.valueOf(paymentMethod.toUpperCase());
            Payment processedPayment = paymentService.processPayment(paymentId, method, discountCode);
            
            if (processedPayment.getPaymentStatus() == PaymentStatus.COMPLETED) {
                redirectAttributes.addFlashAttribute("success", "Payment completed successfully!");
                return "redirect:/payment/success/" + processedPayment.getId();
            } else {
                redirectAttributes.addFlashAttribute("error", "Payment failed. Please try again.");
                return "redirect:/payment/failure/" + processedPayment.getId();
            }

        } catch (Exception e) {
            logger.error("Error retrying payment: {}", e.getMessage(), e);
            redirectAttributes.addFlashAttribute("error", "Payment processing failed: " + e.getMessage());
            return "redirect:/payment/failure/" + paymentId;
        }
    }

    /**
     * Initiate PayHere payment gateway
     */
    @PostMapping("/payhere/initiate")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> initiatePayHerePayment(
            @RequestParam Long paymentId,
            @RequestParam(required = false) String discountCode,
            @RequestParam(required = false) Long loyaltyPointsUsed,
            HttpSession session) {
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            Long userId = (Long) session.getAttribute("userId");
            if (userId == null) {
                response.put("success", false);
                response.put("message", "User not logged in");
                return ResponseEntity.badRequest().body(response);
            }

            // Get payment and verify
            Payment payment = paymentService.getPaymentById(paymentId);
            if (!payment.getUser().getId().equals(userId)) {
                response.put("success", false);
                response.put("message", "Access denied");
                return ResponseEntity.badRequest().body(response);
            }

            // Do not send a paid reservation to the gateway again
            if (payment.getPaymentStatus() == PaymentStatus.COMPLETED) {
                response.put("success", false);
                response.put("message", "This payment is already completed");
                return ResponseEntity.badRequest().body(response);
            }

            // Get reservation details
            Long reservationId = payment.getReservation().getId();
            ReservationDTO reservation = reservationService.getReservationById(reservationId);

            // Apply discount if provided (without completing payment)
            if (discountCode != null && !discountCode.trim().isEmpty()) {
                try {
                    Optional<DiscountCoupon> couponOpt = discountCouponService.validateCoupon(discountCode, payment.getTotalAmount());
                    if (couponOpt.isPresent()) {
                        payment.applyDiscount(couponOpt.get());
                        logger.info("Applied discount {} to payment {}", discountCode, paymentId);
                    }
                } catch (Exception e) {
                    logger.warn("Invalid discount code: {}", discountCode);
                }
            }

            // Apply loyalty points if provided (without completing payment)
            if (loyaltyPointsUsed != null && loyaltyPointsUsed > 0) {
                BigDecimal discountPerPoint = new BigDecimal("20");
                BigDecimal loyaltyDiscount = discountPerPoint.multiply(BigDecimal.valueOf(loyaltyPointsUsed));
                BigDecimal remainingAmount = payment.getFinalAmount();
                if (loyaltyDiscount.compareTo(remainingAmount) > 0) {
                    loyaltyDiscount = remainingAmount;
                }
                payment.applyLoyaltyDiscount(loyaltyPointsUsed, loyaltyDiscount);
                logger.info("Applied {} loyalty points to payment {}", loyaltyPointsUsed, paymentId);
            }

            // Set payment method to CREDIT_CARD for PayHere
            payment.setPaymentMethod(PaymentMethod.CREDIT_CARD);
            payment.setPaymentStatus(PaymentStatus.PROCESSING);
            paymentService.updatePayment(payment);

            // Create PayHere payment request
            String itemDescription = "Parking - " + reservation.getSlotNumber() + " (" + reservation.getReservationCode() + ")";
            String customerEmail = payment.getUser().getEmail() != null ? payment.getUser().getEmail() : "customer@spoton.com";
            String customerPhone = payment.getUser().getPhoneNumber() != null ? payment.getUser().getPhoneNumber() : "+94700000000";
            String customerFirstName = payment.getUser().getFullName() != null ? payment.getUser().getFullName().split(" ")[0] : "SpotOn";
            
            // PayHere does not send a signed status to the return link, and its server
            // notification cannot reach localhost. So each payment gets a private
            // return link that only this browser session can use.
            @SuppressWarnings("unchecked")
            Map<String, Long> returnTokens = (Map<String, Long>) session.getAttribute("payhereReturnTokens");
            if (returnTokens == null) {
                returnTokens = new HashMap<>();
                session.setAttribute("payhereReturnTokens", returnTokens);
            }
            if (returnTokens.size() > 20) {
                returnTokens.clear();
            }
            String returnToken = UUID.randomUUID().toString().replace("-", "");
            returnTokens.put(returnToken, payment.getId());

            Map<String, Object> payHereRequest = payHereService.createPaymentRequest(
                    payment.getPaymentCode(),
                    payment.getFinalAmount().doubleValue(),
                    itemDescription,
                    customerFirstName,
                    "Customer",
                    customerEmail,
                    customerPhone,
                    payHereReturnUrl + "/" + returnToken,
                    payHereCancelUrl,
                    payHereNotifyUrl
            );

            response.put("success", true);
            response.put("paymentData", payHereRequest);
            response.put("gateway_url", payHereService.getPaymentGatewayUrl());
            response.put("paymentId", payment.getId());
            
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error initiating PayHere payment: {}", e.getMessage(), e);
            response.put("success", false);
            response.put("message", "Failed to initiate payment: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * PayHere payment success callback
     */
    @RequestMapping(value = { "/payhere/return", "/payhere/return/{token}" },
            method = { RequestMethod.GET, RequestMethod.POST })
    public String payHereReturn(
            @PathVariable(required = false) String token,
            @RequestParam(required = false) String order_id,
            @RequestParam(required = false) String payment_id,
            @RequestParam(name = "payhere_amount", required = false) String payhereAmount,
            @RequestParam(name = "payhere_currency", required = false) String payhereCurrency,
            @RequestParam(name = "status_code", required = false) String statusCode,
            @RequestParam(required = false) String md5sig,
            @RequestParam Map<String, String> allParams,
            HttpSession session) {

        // PayHere sends different fields in different modes, so log what really arrived.
        logger.info("PayHere return parameters: {}", allParams);
        
        try {
            logger.info("PayHere Return - Order ID: {}, status: {}, amount: {}",
                    order_id, statusCode, payhereAmount);

            // Find the payment with the private return token, or with the order id.
            Payment payment = null;
            boolean trustedReturn = false;
            if (token != null && session.getAttribute("payhereReturnTokens") instanceof Map<?, ?> returnTokens
                    && returnTokens.get(token) instanceof Long tokenPaymentId) {
                payment = paymentService.getPaymentById(tokenPaymentId);
                trustedReturn = payment != null;
            }
            if (payment == null && order_id != null) {
                try {
                    payment = paymentService.getPaymentByCode(order_id);
                } catch (Exception notFound) {
                    payment = null;
                }
            }
            if (payment == null) {
                logger.error("No payment found for PayHere return. Token: {}, order: {}", token, order_id);
                return "redirect:/client/reservations?error=Payment not found";
            }

            if (payment.getPaymentStatus() == PaymentStatus.COMPLETED) {
                return "redirect:/payment/success/" + payment.getId();
            }

            boolean signedResponse = statusCode != null && md5sig != null
                    && payhereAmount != null && payhereCurrency != null;

            // An unsigned return link is only accepted when it came from the browser
            // that started this payment (matching private token).
            if (!signedResponse && !trustedReturn) {
                logger.warn("Unsigned PayHere return was rejected for order {}", order_id);
                return "redirect:/client/reservations?error=Payment could not be verified";
            }

            if (signedResponse) {
                if (!payHereService.verifyWebhookHash(order_id, payhereAmount, payhereCurrency, statusCode, md5sig)) {
                    logger.error("PayHere return signature is invalid for order {}", order_id);
                    return "redirect:/client/reservations?error=Payment could not be verified";
                }

                if (!"2".equals(statusCode)) {
                    payment.setPaymentStatus(PaymentStatus.FAILED);
                    payment.setPaymentGatewayResponse("PayHere: payment not successful, status code " + statusCode);
                    paymentService.updatePayment(payment);
                    return "redirect:/payment/failure/" + payment.getId();
                }

                if (new BigDecimal(payhereAmount).compareTo(payment.getFinalAmount()) < 0) {
                    logger.error("PayHere amount {} is less than the amount due {} for order {}",
                            payhereAmount, payment.getFinalAmount(), order_id);
                    payment.setPaymentStatus(PaymentStatus.FAILED);
                    payment.setPaymentGatewayResponse("PayHere: paid amount " + payhereAmount
                            + " is less than the amount due " + payment.getFinalAmount());
                    paymentService.updatePayment(payment);
                    return "redirect:/payment/failure/" + payment.getId();
                }
            } else {
                logger.warn("PayHere returned no signed status for order {}. The private return token confirms it.",
                        payment.getPaymentCode());
            }

            payment.setPaymentStatus(PaymentStatus.COMPLETED);
            payment.setTransactionId(payment_id != null ? payment_id
                    : (payment.getTransactionId() != null ? payment.getTransactionId() : payment.getPaymentCode()));
            payment.setPaymentProcessedAt(LocalDateTime.now());
            payment.setPaymentGatewayResponse("PayHere: payment approved");
            paymentService.updatePayment(payment);

            try {
                emailService.sendPaymentConfirmationEmail(payment);
            } catch (Exception emailError) {
                logger.error("Failed to send payment confirmation email for payment {}: {}",
                        payment.getId(), emailError.getMessage());
            }

            logger.info("Payment return processed for payment {}", payment.getId());
            return "redirect:/payment/success/" + payment.getId();

        } catch (Exception e) {
            logger.error("Error processing PayHere return: {}", e.getMessage(), e);
            return "redirect:/client/reservations?error=Payment callback failed";
        }
    }

    /**
     * PayHere payment cancel callback
     */
    @GetMapping("/payhere/cancel")
    public String payHereCancel(@RequestParam(required = false) String order_id) {
        try {
            logger.info("PayHere Cancel - Order ID: {}", order_id);

            if (order_id != null) {
                Payment payment = paymentService.getPaymentByCode(order_id);
                if (payment != null && payment.getPaymentStatus() != PaymentStatus.COMPLETED) {
                    payment.setPaymentStatus(PaymentStatus.FAILED);
                    payment.setPaymentGatewayResponse("PayHere payment canceled by user");
                    paymentService.updatePayment(payment);
                    return "redirect:/payment/failure/" + payment.getId();
                }

                if (payment != null) {
                    return "redirect:/payment/success/" + payment.getId();
                }
            }

            return "redirect:/client/reservations?error=Payment canceled";
        } catch (Exception e) {
            logger.error("Error processing PayHere cancel: {}", e.getMessage(), e);
            return "redirect:/client/reservations?error=Payment canceled";
        }
    }

    /**
     * PayHere webhook for server-to-server notification
     */
    @PostMapping("/payhere/webhook")
    @ResponseBody
    public String payHereWebhook(@RequestParam Map<String, String> params) {
        
        try {
            String orderId = params.get("order_id");
            String paymentId = params.get("payment_id");
            String amount = params.get("payhere_amount");
            String currency = params.get("payhere_currency");
            String statusCode = params.get("status_code");
            String md5sig = params.get("md5sig");
            String statusMessage = params.get("status_message");
            String method = params.get("method");
            
            logger.info("PayHere Webhook - Order ID: {}, Status: {}, Payment ID: {}", orderId, statusCode, paymentId);

            if (orderId == null || amount == null || currency == null || statusCode == null || md5sig == null) {
                logger.error("Invalid webhook parameters");
                return "FAILED";
            }

            // Find payment
            Payment payment = paymentService.getPaymentByCode(orderId);
            if (payment == null) {
                logger.error("Payment not found for order ID: {}", orderId);
                return "FAILED";
            }

            boolean alreadyCompleted = payment.getPaymentStatus() == PaymentStatus.COMPLETED;

            // Verify hash
            if (!payHereService.verifyWebhookHash(orderId, amount, currency, statusCode, md5sig)) {
                logger.error("Hash verification failed for webhook");
                return "FAILED";
            }

            if (alreadyCompleted) {
                logger.info("Payment {} already completed before webhook arrival", payment.getId());
                return "OK";
            }

            // Update payment status
            if ("2".equals(statusCode)) {
                payment.setPaymentStatus(PaymentStatus.COMPLETED);
                payment.setTransactionId(paymentId != null ? paymentId : orderId);
                payment.setPaymentGatewayResponse("PayHere Webhook Success" + (statusMessage != null ? ": " + statusMessage : "") + (method != null ? " [" + method + "]" : ""));
                paymentService.updatePayment(payment);
                
                // Send payment confirmation email
                try {
                    emailService.sendPaymentConfirmationEmail(payment);
                    logger.info("Payment confirmation email sent via webhook for order ID: {}", orderId);
                } catch (Exception emailError) {
                    logger.error("Failed to send payment confirmation email for order {}: {}", orderId, emailError.getMessage());
                }
                
                logger.info("Payment {} completed successfully via PayHere webhook. Payment ID: {}", payment.getId(), paymentId);
            } else {
                payment.setPaymentStatus(PaymentStatus.FAILED);
                payment.setPaymentGatewayResponse("PayHere Webhook Failed - Status Code: " + statusCode + (statusMessage != null ? ", Message: " + statusMessage : ""));
                paymentService.updatePayment(payment);
                logger.info("Payment {} failed via PayHere webhook. Status: {}", payment.getId(), statusCode);
            }

            logger.info("Payment updated successfully for order ID: {}", orderId);
            
            return "OK";

        } catch (Exception e) {
            logger.error("Error processing PayHere webhook: {}", e.getMessage(), e);
            return "FAILED";
        }
    }
}