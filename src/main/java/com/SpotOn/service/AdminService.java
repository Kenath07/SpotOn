package com.SpotOn.service;

import com.SpotOn.model.User;
import com.SpotOn.repository.PaymentRepository;
import com.SpotOn.repository.ReservationRepository;
import com.SpotOn.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class AdminService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ParkingLotService parkingLotService;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    public long getTotalUsers() {
        return userRepository.count();
    }

    public long getTotalReservations() {
        return reservationRepository.count();
    }

    public long getTodayReservations() {
        return reservationRepository.findTodaysReservations(LocalDateTime.now()).size();
    }

    public double getTotalRevenue() {
        BigDecimal revenue = paymentRepository.getTotalRevenue();
        return revenue != null ? revenue.doubleValue() : 0.0;
    }

    // New methods for parking lots
    public long getTotalParkingLots() {
        return parkingLotService.getAllParkingLots().size(); // Count all lots since no soft delete
    }

    public Long getTotalParkingCapacity() {
        return parkingLotService.getTotalCapacity(); // Now returns Long
    }

    public List<User> getRecentUsers() {
        return userRepository.findAll(PageRequest.of(0, 5)).getContent();
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }
}
