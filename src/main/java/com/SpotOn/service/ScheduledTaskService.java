package com.SpotOn.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class ScheduledTaskService {

    @Autowired
    private ReservationService reservationService;

    // Run every 5 minutes to clean up expired slot blocks
    @Scheduled(fixedRate = 300000) // 5 minutes = 300000 milliseconds
    public void cleanupExpiredBlocks() {
        try {
            reservationService.cleanupExpiredBlocks();
            System.out.println("Cleaned up expired slot blocks at: " + java.time.LocalDateTime.now());
        } catch (Exception e) {
            System.err.println("Error cleaning up expired blocks: " + e.getMessage());
        }
    }

    // Run every 10 minutes to check for no-show reservations
    @Scheduled(fixedRate = 600000) // 10 minutes = 600000 milliseconds
    public void processNoShowReservations() {
        try {
            reservationService.autoCancelNoShowReservations();
            reservationService.autoCompleteExpiredReservations(); // Add auto-completion
            System.out.println("Processed no-show reservations and expired reservations at: " + java.time.LocalDateTime.now());
        } catch (Exception e) {
            System.err.println("Error processing no-show reservations: " + e.getMessage());
        }
    }

    // Run every hour for general maintenance
    @Scheduled(fixedRate = 3600000) // 1 hour = 3600000 milliseconds
    public void performGeneralMaintenance() {
        try {
            // Run both cleanup tasks together during general maintenance
            reservationService.cleanupExpiredBlocks();
            reservationService.autoCancelNoShowReservations();
            reservationService.autoCompleteExpiredReservations();
            System.out.println("Performed general maintenance at: " + java.time.LocalDateTime.now());
        } catch (Exception e) {
            System.err.println("Error during general maintenance: " + e.getMessage());
        }
    }

    // Run daily at 2 AM for comprehensive cleanup
    @Scheduled(cron = "0 0 2 * * *") // Daily at 2:00 AM
    public void performDailyCleanup() {
        try {
            // Perform comprehensive cleanup
            reservationService.cleanupExpiredBlocks();
            reservationService.autoCancelNoShowReservations();
            System.out.println("Performed daily cleanup at: " + java.time.LocalDateTime.now());
        } catch (Exception e) {
            System.err.println("Error during daily cleanup: " + e.getMessage());
        }
    }
}
