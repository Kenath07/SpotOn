package com.SpotOn.controller;

import com.SpotOn.dto.ReservationDTO;
import com.SpotOn.service.ReservationService;
import com.SpotOn.util.QRCodeGenerator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * Controller for QR Code generation and image serving Provides server-side QR
 * code generation as backup when client-side fails
 */
@Controller
public class QRController {

    @Autowired
    private ReservationService reservationService;

    /**
     * Generate QR code image for a reservation GET
     * /api/qr/reservation/{reservationId}
     */
    @GetMapping("/api/qr/reservation/{reservationId}")
    @ResponseBody
    public ResponseEntity<byte[]> getReservationQRImage(@PathVariable Long reservationId,
            @RequestParam(defaultValue = "300") int size) {
        try {
            ReservationDTO reservation = reservationService.getReservationById(reservationId);
            String qrData = reservation.getQrCode();

            if (qrData == null || qrData.trim().isEmpty()) {
                // Generate QR data if not exists
                qrData = "SpotOn-" + reservation.getReservationCode();
            }

            byte[] qrCodeImage = QRCodeGenerator.generateQRCodeImage(qrData, size, size);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.IMAGE_PNG);
            headers.setContentLength(qrCodeImage.length);
            headers.setCacheControl("public, max-age=3600"); // Cache for 1 hour

            return new ResponseEntity<>(qrCodeImage, headers, HttpStatus.OK);

        } catch (Exception e) {
            System.err.println("Error generating QR code image: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Generate QR code data URL for direct embedding GET
     * /api/qr/reservation/{reservationId}/dataurl
     */
    @GetMapping("/api/qr/reservation/{reservationId}/dataurl")
    @ResponseBody
    public ResponseEntity<Map<String, String>> getReservationQRDataURL(@PathVariable Long reservationId) {
        try {
            ReservationDTO reservation = reservationService.getReservationById(reservationId);
            String qrData = reservation.getQrCode();

            if (qrData == null || qrData.trim().isEmpty()) {
                // Generate QR data if not exists
                qrData = "SpotOn-" + reservation.getReservationCode();
            }

            String dataURL = QRCodeGenerator.generateQRCodeDataURL(qrData);

            Map<String, String> response = new HashMap<>();
            response.put("dataURL", dataURL);
            response.put("qrData", qrData);
            response.put("reservationCode", reservation.getReservationCode());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            System.err.println("Error generating QR code data URL: " + e.getMessage());
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "Failed to generate QR code");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    /**
     * Generate QR code for any text (for testing) POST /api/qr/generate
     */
    @PostMapping("/api/qr/generate")
    @ResponseBody
    public ResponseEntity<Map<String, String>> generateQRCode(@RequestBody Map<String, String> request) {
        try {
            String text = request.get("text");
            if (text == null || text.trim().isEmpty()) {
                Map<String, String> errorResponse = new HashMap<>();
                errorResponse.put("error", "Text is required");
                return ResponseEntity.badRequest().body(errorResponse);
            }

            String dataURL = QRCodeGenerator.generateQRCodeDataURL(text);

            Map<String, String> response = new HashMap<>();
            response.put("dataURL", dataURL);
            response.put("text", text);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            System.err.println("Error generating QR code: " + e.getMessage());
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "Failed to generate QR code");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    /**
     * Health check endpoint GET /api/qr/health
     */
    @GetMapping("/api/qr/health")
    @ResponseBody
    public ResponseEntity<Map<String, String>> healthCheck() {
        Map<String, String> response = new HashMap<>();
        response.put("status", "OK");
        response.put("service", "QR Code Generator");
        response.put("timestamp", java.time.LocalDateTime.now().toString());
        return ResponseEntity.ok(response);
    }

    /**
     * QR Test page (for development/testing) GET /qr-test
     */
    @GetMapping("/qr-test")
    public String qrTestPage() {
        return "qr-test";
    }
}
