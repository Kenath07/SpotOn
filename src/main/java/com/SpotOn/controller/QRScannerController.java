package com.SpotOn.controller;

import com.SpotOn.dto.ReservationDTO;
import com.SpotOn.model.Payment;
import com.SpotOn.service.PaymentService;
import com.SpotOn.service.ReservationService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/mobile/qr")
@CrossOrigin(origins = "*") // Allow mobile app access
public class QRScannerController {

    @Autowired
    private ReservationService reservationService;
    
    @Autowired
    private PaymentService paymentService;

    // DTO for QR scan requests
    public static class QRScanRequest {

        private String qrCode;
        private String action; // "START" or "END"
        private LocalDateTime timestamp;

        public QRScanRequest() {
        }

        public String getQrCode() {
            return qrCode;
        }

        public void setQrCode(String qrCode) {
            this.qrCode = qrCode;
        }

        public String getAction() {
            return action;
        }

        public void setAction(String action) {
            this.action = action;
        }

        public LocalDateTime getTimestamp() {
            return timestamp;
        }

        public void setTimestamp(LocalDateTime timestamp) {
            this.timestamp = timestamp;
        }
    }

    // Validate QR code and get reservation info
    @PostMapping("/validate")
    public ResponseEntity<Map<String, Object>> validateQRCode(@RequestBody Map<String, String> request) {
        try {
            String qrCode = request.get("qrCode");
            if (qrCode == null || qrCode.trim().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                        "valid", false,
                        "message", "QR code is required"
                ));
            }

            // Log the received QR code for debugging
            System.out.println("Validating QR code: " + qrCode);

            ReservationDTO reservation = reservationService.getReservationByQRCode(qrCode);

            Map<String, Object> reservationInfo = new HashMap<>();
            reservationInfo.put("id", reservation.getId());
            reservationInfo.put("reservationCode", reservation.getReservationCode());
            reservationInfo.put("slotNumber", reservation.getSlotNumber());
            reservationInfo.put("slotLocation", reservation.getSlotLocation());
            reservationInfo.put("userName", reservation.getUserName());
            reservationInfo.put("vehicleLicensePlate", reservation.getVehicleLicensePlate());
            reservationInfo.put("status", reservation.getStatus().toString());
            reservationInfo.put("startTime", reservation.getStartTime());
            reservationInfo.put("endTime", reservation.getEndTime());
            reservationInfo.put("estimatedCost", reservation.getEstimatedCost());
            reservationInfo.put("hourlyRate", reservation.getHourlyRate());
            reservationInfo.put("isVipSection", reservation.isVipSection());

            Map<String, Object> response = Map.of(
                    "valid", true,
                    "reservation", reservationInfo,
                    "availableActions", getAvailableActions(reservation)
            );

            return ResponseEntity.ok(response);

        } catch (Exception e) {

            System.err.println("QR validation error: " + e.getMessage());
            return ResponseEntity.badRequest().body(Map.of(
                    "valid", false,
                    "message", "Invalid QR code: " + e.getMessage()
            ));
        }
    }

    // Start parking session via QR scan
    @PostMapping("/start")
    public ResponseEntity<Map<String, Object>> startParkingSession(@Valid @RequestBody QRScanRequest request) {
        try {
            if (!"START".equals(request.getAction())) {
                return ResponseEntity.badRequest().body(Map.of(
                        "success", false,
                        "message", "Invalid action. Expected 'START'"
                ));
            }

            LocalDateTime startTime = request.getTimestamp() != null ? request.getTimestamp() : LocalDateTime.now();
            ReservationDTO reservation = reservationService.startReservation(request.getQrCode(), startTime);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Parking session started successfully",
                    "reservation", Map.of(
                            "id", reservation.getId(),
                            "reservationCode", reservation.getReservationCode(),
                            "slotNumber", reservation.getSlotNumber(),
                            "actualStartTime", reservation.getActualStartTime(),
                            "status", reservation.getStatus().toString(),
                            "hourlyRate", reservation.getHourlyRate()
                    ),
                    "startTime", startTime
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", e.getMessage()
            ));
        }
    }

    // End parking session via QR scan
    @PostMapping("/end")
    public ResponseEntity<Map<String, Object>> endParkingSession(@Valid @RequestBody QRScanRequest request) {
        try {
            if (!"END".equals(request.getAction())) {
                return ResponseEntity.badRequest().body(Map.of(
                        "success", false,
                        "message", "Invalid action. Expected 'END'"
                ));
            }

            LocalDateTime endTime = request.getTimestamp() != null ? request.getTimestamp() : LocalDateTime.now();
            ReservationDTO reservation = reservationService.endReservation(request.getQrCode(), endTime);

            // Calculate duration
            long minutes = 0;
            if (reservation.getActualStartTime() != null && reservation.getActualEndTime() != null) {
                minutes = java.time.Duration.between(reservation.getActualStartTime(), reservation.getActualEndTime()).toMinutes();
            }
            double hours = Math.max(1.0, Math.ceil(minutes / 60.0));

            BigDecimal finalCost = reservation.getFinalCost() != null ? reservation.getFinalCost() : BigDecimal.ZERO;

            // Compare the final cost with the money already paid for this booking.
            // A prepaid booking that ends early gets a refund. A short payment asks for the difference.
            BigDecimal amountPaid = null;
            BigDecimal refundAmount = BigDecimal.ZERO;
            BigDecimal amountDue = BigDecimal.ZERO;
            boolean requiresPayment = true;
            String message;

            Optional<Payment> paymentOpt = paymentService.getPaymentByReservationId(reservation.getId());
            if (paymentOpt.isPresent() && paymentOpt.get().getPaymentStatus() == Payment.PaymentStatus.COMPLETED) {
                Payment payment = paymentOpt.get();
                amountPaid = payment.getFinalAmount();

                int comparison = amountPaid.compareTo(finalCost);
                if (comparison > 0) {
                    refundAmount = amountPaid.subtract(finalCost);
                    BigDecimal previousRefund = payment.getRefundAmount() != null ? payment.getRefundAmount() : BigDecimal.ZERO;
                    payment.setRefundAmount(previousRefund.add(refundAmount));
                    payment.setFinalAmount(finalCost);
                    payment.setPaymentGatewayResponse("Early exit: refund of LKR " + refundAmount
                            + " from prepaid LKR " + amountPaid);
                    paymentService.updatePayment(payment);
                    requiresPayment = false;
                    message = "Parking session ended early. Refund of LKR " + refundAmount
                            + " will be returned to the customer.";
                } else if (comparison < 0) {
                    amountDue = finalCost.subtract(amountPaid);
                    message = "Parking session ended. Extra payment of LKR " + amountDue + " is due.";
                } else {
                    requiresPayment = false;
                    message = "Parking session ended. The payment is already complete.";
                }
            } else {
                message = "Parking session ended. Please login to your SpotOn account to complete payment.";
            }

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", message);
            response.put("reservation", Map.of(
                    "id", reservation.getId(),
                    "reservationCode", reservation.getReservationCode(),
                    "slotNumber", reservation.getSlotNumber(),
                    "actualStartTime", reservation.getActualStartTime(),
                    "actualEndTime", reservation.getActualEndTime(),
                    "status", reservation.getStatus().toString(),
                    "finalCost", finalCost,
                    "hourlyRate", reservation.getHourlyRate(),
                    "durationMinutes", minutes,
                    "durationHours", hours
            ));
            response.put("endTime", endTime);
            response.put("totalCost", finalCost);
            response.put("duration", String.format("%.1f hours (%d minutes)", hours, minutes));
            response.put("requiresPayment", requiresPayment);
            response.put("amountDue", amountDue);
            response.put("refundAmount", refundAmount);
            if (amountPaid != null) {
                response.put("amountPaid", amountPaid);
            }
            if (requiresPayment) {
                response.put("paymentInstructions", "Login to your SpotOn account and go to 'My Reservations' to complete payment for reservation "
                        + reservation.getReservationCode());
            }

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", e.getMessage()
            ));
        }
    }

    // Get reservation status
    @GetMapping("/status/{qrCode}")
    public ResponseEntity<Map<String, Object>> getReservationStatus(@PathVariable String qrCode) {
        try {
            ReservationDTO reservation = reservationService.getReservationByQRCode(qrCode);

            Map<String, Object> reservationInfo = new HashMap<>();
            reservationInfo.put("id", reservation.getId());
            reservationInfo.put("reservationCode", reservation.getReservationCode());
            reservationInfo.put("status", reservation.getStatus().toString());
            reservationInfo.put("slotNumber", reservation.getSlotNumber());
            reservationInfo.put("slotLocation", reservation.getSlotLocation());
            reservationInfo.put("userName", reservation.getUserName());
            reservationInfo.put("vehicleLicensePlate", reservation.getVehicleLicensePlate());
            reservationInfo.put("startTime", reservation.getStartTime());
            reservationInfo.put("endTime", reservation.getEndTime());
            reservationInfo.put("actualStartTime", reservation.getActualStartTime());
            reservationInfo.put("actualEndTime", reservation.getActualEndTime());
            reservationInfo.put("estimatedCost", reservation.getEstimatedCost());
            reservationInfo.put("finalCost", reservation.getFinalCost());
            reservationInfo.put("hourlyRate", reservation.getHourlyRate());
            reservationInfo.put("isVipSection", reservation.isVipSection());

            Map<String, Object> response = Map.of(
                    "reservation", reservationInfo,
                    "availableActions", getAvailableActions(reservation),
                    "timestamp", LocalDateTime.now()
            );

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", true,
                    "message", e.getMessage()
            ));
        }
    }

    // Get payment details for completed reservation
    @GetMapping("/payment-details/{qrCode}")
    public ResponseEntity<Map<String, Object>> getPaymentDetails(@PathVariable String qrCode) {
        try {
            ReservationDTO reservation = reservationService.getReservationByQRCode(qrCode);
            
            if (!reservation.getStatus().toString().equals("COMPLETED")) {
                return ResponseEntity.badRequest().body(Map.of(
                        "error", true,
                        "message", "Reservation must be completed to view payment details"
                ));
            }
            
            // Calculate duration and final cost
            long minutes = 0;
            if (reservation.getActualStartTime() != null && reservation.getActualEndTime() != null) {
                minutes = java.time.Duration.between(reservation.getActualStartTime(), reservation.getActualEndTime()).toMinutes();
            }
            double hours = Math.max(1.0, Math.ceil(minutes / 60.0));
            
            Map<String, Object> paymentDetails = new HashMap<>();
            paymentDetails.put("reservationId", reservation.getId());
            paymentDetails.put("reservationCode", reservation.getReservationCode());
            paymentDetails.put("slotNumber", reservation.getSlotNumber());
            paymentDetails.put("vehicleLicensePlate", reservation.getVehicleLicensePlate());
            paymentDetails.put("userName", reservation.getUserName());
            paymentDetails.put("actualStartTime", reservation.getActualStartTime());
            paymentDetails.put("actualEndTime", reservation.getActualEndTime());
            paymentDetails.put("durationMinutes", minutes);
            paymentDetails.put("durationHours", hours);
            paymentDetails.put("hourlyRate", reservation.getHourlyRate());
            paymentDetails.put("totalAmount", reservation.getFinalCost());

            // A booking may already be paid. Show that instead of asking for money again.
            Optional<Payment> paymentOpt = paymentService.getPaymentByReservationId(reservation.getId());
            boolean paymentRequired = true;
            if (paymentOpt.isPresent()) {
                Payment payment = paymentOpt.get();
                paymentDetails.put("amountPaid", payment.getFinalAmount());
                paymentDetails.put("refundAmount", payment.getRefundAmount());
                paymentRequired = payment.getPaymentStatus() != Payment.PaymentStatus.COMPLETED;
            }
            paymentDetails.put("paymentRequired", paymentRequired);
            paymentDetails.put("paymentInstructions", paymentRequired
                    ? "Login to your SpotOn account and go to 'My Reservations' to complete payment"
                    : "This booking is already paid");
            
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "paymentDetails", paymentDetails
            ));
            
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", true,
                    "message", e.getMessage()
            ));
        }
    }

    // Health check for mobile app
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> healthCheck() {
        return ResponseEntity.ok(Map.of(
                "status", "OK",
                "service", "SpotOn QR Scanner API",
                "timestamp", LocalDateTime.now(),
                "version", "1.0"
        ));
    }

    // Helper method to determine available actions based on reservation status
    private Object getAvailableActions(ReservationDTO reservation) {
        switch (reservation.getStatus()) {
            case CONFIRMED:
                return new String[]{"START"};
            case IN_PROGRESS:
                return new String[]{"END"};
            case COMPLETED:
            case CANCELLED:
            case NO_SHOW:
                return new String[]{};
            default:
                return new String[]{};
        }
    }

    // Bulk operations for testing (can be removed in production)
    @PostMapping("/test/bulk-start")
    public ResponseEntity<Map<String, Object>> bulkStartSessions(@RequestBody Map<String, Object> request) {
        // This endpoint can be used for testing multiple QR codes at once
        // Implementation depends on testing requirements
        return ResponseEntity.ok(Map.of(
                "message", "Bulk start endpoint - implement as needed for testing",
                "timestamp", LocalDateTime.now()
        ));
    }

    @PostMapping("/test/bulk-end")
    public ResponseEntity<Map<String, Object>> bulkEndSessions(@RequestBody Map<String, Object> request) {
        // This endpoint can be used for testing multiple QR codes at once
        // Implementation depends on testing requirements
        return ResponseEntity.ok(Map.of(
                "message", "Bulk end endpoint - implement as needed for testing",
                "timestamp", LocalDateTime.now()
        ));
    }
}
