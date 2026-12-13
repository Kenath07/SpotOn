package com.SpotOn.config;

import com.SpotOn.model.*;
import com.SpotOn.model.ParkingSlot.SlotSection;
import com.SpotOn.model.ParkingSlot.SlotStatus;
import com.SpotOn.model.Reservation.ReservationStatus;
import com.SpotOn.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Seeds demo data once, when the database is empty.
 * Manager logins are stored in the users table, so admin login no longer
 * uses hardcoded credentials.
 */
@Component
@Profile("!test")
public class DataSeeder implements CommandLineRunner {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private ParkingLotRepository parkingLotRepository;

    @Autowired
    private ParkingSlotRepository parkingSlotRepository;

    @Autowired
    private LotPricingRepository lotPricingRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private DiscountCouponRepository discountCouponRepository;

    @Autowired
    private LoyaltyPointsRepository loyaltyPointsRepository;

    @Autowired
    private FeedbackRepository feedbackRepository;

    @Autowired
    private InquiryRepository inquiryRepository;

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) {
            System.out.println("SEED: database already has data, seeding skipped");
            return;
        }

        System.out.println("SEED: creating demo data");

        // ---------- Manager accounts (login: username / username + 123) ----------
        User lotManager = seedManager("lotm", "Lot Manager", "lotm@spoton.lk", "0770000001", "LOT_MANAGER");
        seedManager("slotm", "Slot Manager", "slotm@spoton.lk", "0770000002", "SLOT_MANAGER");
        seedManager("resm", "Reservation Manager", "resm@spoton.lk", "0770000003", "RESERVATION_MANAGER");
        seedManager("finm", "Finance Manager", "finm@spoton.lk", "0770000004", "FINANCE_MANAGER");
        seedManager("supm", "Support Manager", "supm@spoton.lk", "0770000005", "SUPPORT_MANAGER");
        seedManager("vehm", "Vehicle Manager", "vehm@spoton.lk", "0770000006", "VEHICLE_MANAGER");
        seedManager("loym", "Loyalty Manager", "loym@spoton.lk", "0770000007", "LOYALTY_MANAGER");
        seedManager("cashm", "Cash Collection Manager", "cashm@spoton.lk", "0770000008", "CASH_COLLECTION_MANAGER");

        // ---------- Customers (all: password123) ----------
        User kasun = seedCustomer("kasun", "Kasun Perera", "kasun@example.com", "0771234567");
        User nimal = seedCustomer("nimal", "Nimal Silva", "nimal@example.com", "0771234568");
        User amara = seedCustomer("amara", "Amara Fernando", "amara@example.com", "0771234569");

        // ---------- Vehicles ----------
        Car car = new Car(kasun, "CAB-1234", "Toyota", "Aqua", "White", 2020);
        vehicleRepository.save(car);

        Bike bike = new Bike(nimal, "BCA-5678", "Honda", "Dio", "Blue", 2022);
        vehicleRepository.save(bike);

        Jeep jeep = new Jeep(amara, "CJ-9012", "Suzuki", "Jimny", "Green", 2021);
        vehicleRepository.save(jeep);

        Van van = new Van(kasun, "CV-3456", "Toyota", "KDH", "Silver", 2019);
        vehicleRepository.save(van);

        // ---------- Parking lots ----------
        ParkingLot lotA = new ParkingLot("Main City Lot", "Colombo Fort", "Ground",
                "Main lot near the station", 20);
        parkingLotRepository.save(lotA);

        ParkingLot lotB = new ParkingLot("Mall Basement", "Kandy Road", "Basement 1",
                "Covered parking at the mall", 12);
        parkingLotRepository.save(lotB);

        // ---------- Slots ----------
        ParkingSlot a1 = seedSlot(lotA, "L1-A-R1-C1", SlotSection.BLOCK_A, 1, 1);
        parkingSlotRepository.save(a1);
        ParkingSlot a2 = seedSlot(lotA, "L1-A-R1-C2", SlotSection.BLOCK_A, 1, 2);
        parkingSlotRepository.save(a2);
        ParkingSlot a3 = seedSlot(lotA, "L1-A-R1-C3", SlotSection.BLOCK_A, 1, 3);
        parkingSlotRepository.save(a3);
        ParkingSlot vip1 = seedSlot(lotA, "L1-V-R1-C1", SlotSection.VIP, 1, 1);
        parkingSlotRepository.save(vip1);
        ParkingSlot b1 = seedSlot(lotB, "L2-B-R1-C1", SlotSection.BLOCK_B, 1, 1);
        parkingSlotRepository.save(b1);
        ParkingSlot b2 = seedSlot(lotB, "L2-B-R1-C2", SlotSection.BLOCK_B, 1, 2);
        parkingSlotRepository.save(b2);

        // ---------- Pricing ----------
        lotPricingRepository.save(new LotPricing(lotA, false, new BigDecimal("150.00")));
        lotPricingRepository.save(new LotPricing(lotA, true, new BigDecimal("250.00")));
        lotPricingRepository.save(new LotPricing(lotB, false, new BigDecimal("120.00")));

        // ---------- Coupons ----------
        DiscountCoupon welcome = new DiscountCoupon();
        welcome.setCouponCode("WELCOME10");
        welcome.setDescription("10% off your first booking");
        welcome.setDiscountType(DiscountCoupon.DiscountType.PERCENTAGE);
        welcome.setDiscountValue(new BigDecimal("10.00"));
        welcome.setMinimumAmount(new BigDecimal("500.00"));
        welcome.setMaximumDiscount(new BigDecimal("500.00"));
        welcome.setUsageLimit(100);
        welcome.setValidFrom(LocalDate.now().minusDays(1));
        welcome.setValidUntil(LocalDate.now().plusDays(90));
        welcome.setActive(true);
        discountCouponRepository.save(welcome);

        DiscountCoupon flat = new DiscountCoupon();
        flat.setCouponCode("FLAT200");
        flat.setDescription("LKR 200 off bookings above LKR 1000");
        flat.setDiscountType(DiscountCoupon.DiscountType.FIXED_AMOUNT);
        flat.setDiscountValue(new BigDecimal("200.00"));
        flat.setMinimumAmount(new BigDecimal("1000.00"));
        flat.setUsageLimit(50);
        flat.setValidFrom(LocalDate.now().minusDays(1));
        flat.setValidUntil(LocalDate.now().plusDays(60));
        flat.setActive(true);
        discountCouponRepository.save(flat);

        // ---------- Reservations ----------
        LocalDateTime now = LocalDateTime.now();

        // 1. Completed booking with a paid payment
        Reservation completed = new Reservation(kasun, a1, car, now.minusDays(2),
                new BigDecimal("150.00"), false);
        completed.setReservationCode("RSV-1001");
        completed.setQrCode("SPOTON-QR-1001");
        completed.setStatus(ReservationStatus.COMPLETED);
        completed.setEndTime(now.minusDays(2).plusHours(3));
        completed.setActualStartTime(now.minusDays(2));
        completed.setActualEndTime(now.minusDays(2).plusHours(3));
        completed.setEstimatedCost(new BigDecimal("450.00"));
        completed.setFinalCost(new BigDecimal("450.00"));
        reservationRepository.save(completed);

        Payment paid = new Payment(completed, kasun, new BigDecimal("450.00"),
                Payment.PaymentMethod.CREDIT_CARD);
        paid.setPaymentCode("PAY-SEED-1001");
        paid.setPaymentStatus(Payment.PaymentStatus.COMPLETED);
        paid.setPaymentProcessedAt(now.minusDays(2).plusMinutes(5));
        paymentRepository.save(paid);

        // 2. Confirmed booking for tomorrow, payment pending
        Reservation confirmed = new Reservation(nimal, a2, bike, now.plusDays(1),
                new BigDecimal("150.00"), false);
        confirmed.setReservationCode("RSV-1002");
        confirmed.setQrCode("SPOTON-QR-1002");
        confirmed.setStatus(ReservationStatus.CONFIRMED);
        confirmed.setEndTime(now.plusDays(1).plusHours(2));
        confirmed.setEstimatedCost(new BigDecimal("300.00"));
        reservationRepository.save(confirmed);
        a2.setSlotStatus(SlotStatus.RESERVED);
        parkingSlotRepository.save(a2);

        Payment pending = new Payment(confirmed, nimal, new BigDecimal("300.00"),
                Payment.PaymentMethod.CASH);
        pending.setPaymentCode("PAY-SEED-1002");
        pending.setPaymentStatus(Payment.PaymentStatus.PENDING);
        paymentRepository.save(pending);

        // 3. Pending VIP booking for next week
        Reservation pendingBooking = new Reservation(amara, vip1, jeep, now.plusDays(7),
                new BigDecimal("250.00"), true);
        pendingBooking.setReservationCode("RSV-1003");
        pendingBooking.setQrCode("SPOTON-QR-1003");
        pendingBooking.setStatus(ReservationStatus.PENDING);
        pendingBooking.setEndTime(now.plusDays(7).plusHours(4));
        pendingBooking.setEstimatedCost(new BigDecimal("1000.00"));
        reservationRepository.save(pendingBooking);

        // 4. Booking later today at the second lot, so "today" counters are not zero.
        // The start time stays in the future, otherwise the scheduled job marks it as no-show.
        LocalDateTime todayStart = now.plusHours(2).withMinute(0).withSecond(0).withNano(0);
        Reservation todays = new Reservation(kasun, b1, van, todayStart,
                new BigDecimal("120.00"), false);
        todays.setReservationCode("RSV-1004");
        todays.setQrCode("SPOTON-QR-1004");
        todays.setStatus(ReservationStatus.CONFIRMED);
        todays.setEndTime(todayStart.plusHours(3));
        todays.setEstimatedCost(new BigDecimal("360.00"));
        reservationRepository.save(todays);
        b1.setSlotStatus(SlotStatus.RESERVED);
        parkingSlotRepository.save(b1);

        // ---------- Loyalty points ----------
        LoyaltyPoints points = new LoyaltyPoints(kasun, 250L, "BOOKING_EARNED");
        loyaltyPointsRepository.save(points);

        LoyaltyPoints awarded = new LoyaltyPoints(nimal, 100L, "ADMIN_AWARDED");
        loyaltyPointsRepository.save(awarded);

        // ---------- Feedback ----------
        Feedback feedback = new Feedback(completed, kasun, 5, "Very easy to park",
                "Slot was clean and the QR entry worked fast.", Feedback.FeedbackCategory.PARKING_EXPERIENCE);
        feedbackRepository.save(feedback);

        // ---------- Inquiry ----------
        Inquiry inquiry = new Inquiry(amara, "Change booking time",
                "Can I move my VIP booking to the morning?", Inquiry.InquiryCategory.BOOKING_ISSUE,
                Inquiry.InquiryPriority.MEDIUM);
        inquiryRepository.save(inquiry);

        System.out.println("SEED: demo data created. Customer login: kasun / password123");
        System.out.println("SEED: manager logins: lotm/lotm123, finm/finm123, resm/resm123, ...");
    }

    private User seedManager(String username, String fullName, String email, String phone, String role) {
        User user = new User(username, email, encoder.encode(username + "123"), fullName, phone);
        user.setRole(role);
        return userRepository.save(user);
    }

    private User seedCustomer(String username, String fullName, String email, String phone) {
        User user = new User(username, email, encoder.encode("password123"), fullName, phone);
        user.setRole("CUSTOMER");
        return userRepository.save(user);
    }

    private ParkingSlot seedSlot(ParkingLot lot, String number, SlotSection section, int row, int col) {
        ParkingSlot slot = new ParkingSlot(lot, number, section, row, col);
        slot.setSlotStatus(SlotStatus.AVAILABLE);
        slot.setIsActive(true);
        return slot;
    }
}
