package com.SpotOn;

import com.SpotOn.model.Car;
import com.SpotOn.model.DiscountCoupon;
import com.SpotOn.model.LotPricing;
import com.SpotOn.model.LoyaltyPoints;
import com.SpotOn.model.ParkingLot;
import com.SpotOn.model.ParkingSlot;
import com.SpotOn.model.ParkingSlot.SlotSection;
import com.SpotOn.model.Payment;
import com.SpotOn.model.Reservation;
import com.SpotOn.model.User;
import com.SpotOn.repository.DiscountCouponRepository;
import com.SpotOn.repository.LotPricingRepository;
import com.SpotOn.repository.LoyaltyPointsRepository;
import com.SpotOn.repository.ParkingLotRepository;
import com.SpotOn.repository.ParkingSlotRepository;
import com.SpotOn.repository.PaymentRepository;
import com.SpotOn.repository.ReservationRepository;
import com.SpotOn.repository.UserRepository;
import com.SpotOn.repository.VehicleRepository;
import com.SpotOn.service.PayHereService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Integration tests for the payment flow: checkout page, access rules,
 * discount coupons, PayHere initiation and webhook signatures, and loyalty
 * point payment. These tests do not call the random payment gateway
 * simulation, so they are deterministic.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class PaymentFlowTest {

    private static final String TEST_MERCHANT_ID = "TESTMERCHANT";
    private static final String TEST_MERCHANT_SECRET = "TESTSECRET";

    @Autowired
    private MockMvc mockMvc;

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
    private PayHereService payHereService;

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    private static final AtomicInteger SEQ = new AtomicInteger(1);
    private static long phoneCounter = 7200000000L;

    private String uniq(String prefix) {
        return prefix + SEQ.getAndIncrement();
    }

    private String nextPhone() {
        return String.valueOf(phoneCounter++);
    }

    private User createCustomer(String prefix) {
        String name = uniq(prefix);
        User user = new User(name, name + "@example.com",
                encoder.encode("password123"), "Payment User", nextPhone());
        user.setRole("CUSTOMER");
        return userRepository.save(user);
    }

    private Car createCar(User owner) {
        return vehicleRepository.save(
                new Car(owner, uniq("PY-"), "Honda", "Fit", "Blue", 2021));
    }

    private MockHttpSession login(String username) throws Exception {
        MvcResult result = mockMvc.perform(post("/login")
                        .param("username", username)
                        .param("password", "password123"))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    private ParkingSlot createSlot(BigDecimal rate) {
        ParkingLot lot = parkingLotRepository.save(
                new ParkingLot(uniq("Payment Lot "), uniq("Payment Road "),
                        "Level 1", "test lot", 2));
        ParkingSlot slot = parkingSlotRepository.save(
                new ParkingSlot(lot, uniq("PY-S"), SlotSection.BLOCK_A, 1, 1));
        lotPricingRepository.save(new LotPricing(lot, false, rate));
        return slot;
    }

    /** Books a 3-hour slot (3 x 100 = 300) for the given customer. */
    private Reservation bookThreeHourSlot(User customer, MockHttpSession session,
            ParkingSlot slot, Car car, String date) throws Exception {
        String body = """
                {"parkingSlotId":%d,"vehicleId":%d,"startTime":"%sT09:00:00","endTime":"%sT12:00:00"}
                """.formatted(slot.getId(), car.getId(), date, date);
        mockMvc.perform(post("/api/client/reservations")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
        return reservationRepository.findByUserIdOrderByCreatedAtDesc(customer.getId()).get(0);
    }

    /** Opens the checkout page which creates the PENDING payment. */
    private Payment createPendingPayment(MockHttpSession session, Reservation reservation)
            throws Exception {
        mockMvc.perform(get("/payment/checkout/" + reservation.getId()).session(session))
                .andExpect(status().isOk());
        return paymentRepository.findByReservationId(reservation.getId()).orElseThrow();
    }

    @Test
    public void checkoutCreatesPendingPaymentAndOwnerChecksApply() throws Exception {
        User customer = createCustomer("pyown");
        Car car = createCar(customer);
        User other = createCustomer("pyoth");
        ParkingSlot slot = createSlot(new BigDecimal("100.00"));
        MockHttpSession session = login(customer.getUsername());
        MockHttpSession otherSession = login(other.getUsername());

        Reservation reservation = bookThreeHourSlot(customer, session, slot, car, "2030-04-01");

        // Not logged in
        mockMvc.perform(get("/payment/checkout/" + reservation.getId()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/auth/login"));

        // Another customer cannot open the checkout and no payment is created
        mockMvc.perform(get("/payment/checkout/" + reservation.getId()).session(otherSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/client/reservations?error=*"));
        assertThat(paymentRepository.findByReservationId(reservation.getId())).isEmpty();

        // Owner opens the checkout
        mockMvc.perform(get("/payment/checkout/" + reservation.getId()).session(session))
                .andExpect(status().isOk())
                .andExpect(view().name("client/checkout"))
                .andExpect(model().attributeExists("payment"))
                .andExpect(model().attributeExists("reservation"));

        Payment payment = paymentRepository.findByReservationId(reservation.getId()).orElseThrow();
        assertThat(payment.getPaymentStatus()).isEqualTo(Payment.PaymentStatus.PENDING);
        assertThat(payment.getTotalAmount()).isEqualByComparingTo("300.00");

        mockMvc.perform(get("/payment/api/details/" + payment.getId()).session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentStatus").value("PENDING"))
                .andExpect(jsonPath("$.totalAmount").value(300.00))
                .andExpect(jsonPath("$.finalAmount").value(300.00));

        mockMvc.perform(get("/payment/api/details/" + payment.getId()).session(otherSession))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Access denied"));

        mockMvc.perform(get("/payment/api/details/" + payment.getId()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("User not logged in"));
    }

    @Test
    public void discountCouponIsValidatedAndAppliedToPayment() throws Exception {
        DiscountCoupon coupon = new DiscountCoupon();
        coupon.setCouponCode(uniq("TST"));
        coupon.setDescription("10 percent test coupon");
        coupon.setDiscountType(DiscountCoupon.DiscountType.PERCENTAGE);
        coupon.setDiscountValue(new BigDecimal("10"));
        coupon.setMinimumAmount(new BigDecimal("100.00"));
        coupon.setValidFrom(LocalDate.now().minusDays(1));
        coupon.setValidUntil(LocalDate.now().plusDays(30));
        coupon.setUsageLimit(5);
        coupon.setActive(true);
        coupon = discountCouponRepository.save(coupon);
        String code = coupon.getCouponCode();

        mockMvc.perform(post("/payment/validate-discount")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"discountCode\":\"" + code + "\",\"amount\":300}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.discountAmount").value(30.00))
                .andExpect(jsonPath("$.finalAmount").value(270.00));

        mockMvc.perform(post("/payment/validate-discount")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"discountCode\":\"NOPE000\",\"amount\":300}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(false));

        // Below the minimum amount
        mockMvc.perform(post("/payment/validate-discount")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"discountCode\":\"" + code + "\",\"amount\":50}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(false));

        User customer = createCustomer("pycoup");
        Car car = createCar(customer);
        ParkingSlot slot = createSlot(new BigDecimal("100.00"));
        MockHttpSession session = login(customer.getUsername());
        Reservation reservation = bookThreeHourSlot(customer, session, slot, car, "2030-04-02");
        Payment payment = createPendingPayment(session, reservation);

        mockMvc.perform(post("/payment/payhere/initiate")
                        .session(session)
                        .param("paymentId", payment.getId().toString())
                        .param("discountCode", code))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.paymentData.amount").value("270.00"));

        Payment updated = paymentRepository.findById(payment.getId()).orElseThrow();
        assertThat(updated.getDiscountAmount()).isEqualByComparingTo("30.00");
        assertThat(updated.getFinalAmount()).isEqualByComparingTo("270.00");
        assertThat(updated.getDiscountCodeUsed()).isEqualTo(code);
        assertThat(updated.getPaymentStatus()).isEqualTo(Payment.PaymentStatus.PROCESSING);
    }

    @Test
    public void payHereInitiateAndSignedWebhookCompletePayment() throws Exception {
        User customer = createCustomer("pypay");
        Car car = createCar(customer);
        User other = createCustomer("pypayo");
        ParkingSlot slot = createSlot(new BigDecimal("100.00"));
        MockHttpSession session = login(customer.getUsername());
        MockHttpSession otherSession = login(other.getUsername());
        Reservation reservation = bookThreeHourSlot(customer, session, slot, car, "2030-04-03");
        Payment payment = createPendingPayment(session, reservation);
        String paymentCode = payment.getPaymentCode();

        // Not logged in
        mockMvc.perform(post("/payment/payhere/initiate")
                        .param("paymentId", payment.getId().toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("User not logged in"));

        // Another customer cannot start this payment
        mockMvc.perform(post("/payment/payhere/initiate")
                        .session(otherSession)
                        .param("paymentId", payment.getId().toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Access denied"));

        // Owner starts the PayHere payment
        mockMvc.perform(post("/payment/payhere/initiate")
                        .session(session)
                        .param("paymentId", payment.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.gateway_url").value("https://sandbox.payhere.lk/pay/checkout"))
                .andExpect(jsonPath("$.paymentData.merchant_id").value(TEST_MERCHANT_ID))
                .andExpect(jsonPath("$.paymentData.order_id").value(paymentCode))
                .andExpect(jsonPath("$.paymentData.amount").value("300.00"))
                .andExpect(jsonPath("$.paymentData.currency").value("LKR"))
                .andExpect(jsonPath("$.paymentData.hash").isNotEmpty())
                .andExpect(jsonPath("$.paymentData.return_url", containsString("/payment/payhere/return/")));

        assertThat(paymentRepository.findById(payment.getId()).orElseThrow().getPaymentStatus())
                .isEqualTo(Payment.PaymentStatus.PROCESSING);

        // Webhook with a wrong signature is rejected and changes nothing
        mockMvc.perform(post("/payment/payhere/webhook")
                        .param("order_id", paymentCode)
                        .param("payment_id", "PH-1001")
                        .param("payhere_amount", "300.00")
                        .param("payhere_currency", "LKR")
                        .param("status_code", "2")
                        .param("md5sig", "INVALID"))
                .andExpect(status().isOk())
                .andExpect(content().string("FAILED"));
        assertThat(paymentRepository.findById(payment.getId()).orElseThrow().getPaymentStatus())
                .isEqualTo(Payment.PaymentStatus.PROCESSING);

        // Webhook with a valid PayHere signature completes the payment
        String secretHash = payHereService.generateHash(TEST_MERCHANT_SECRET);
        String validSignature = payHereService.generateHash(
                TEST_MERCHANT_ID + paymentCode + "300.00" + "LKR" + "2" + secretHash);

        mockMvc.perform(post("/payment/payhere/webhook")
                        .param("order_id", paymentCode)
                        .param("payment_id", "PH-1001")
                        .param("payhere_amount", "300.00")
                        .param("payhere_currency", "LKR")
                        .param("status_code", "2")
                        .param("md5sig", validSignature))
                .andExpect(status().isOk())
                .andExpect(content().string("OK"));

        Payment completed = paymentRepository.findById(payment.getId()).orElseThrow();
        assertThat(completed.getPaymentStatus()).isEqualTo(Payment.PaymentStatus.COMPLETED);
        assertThat(completed.getTransactionId()).isEqualTo("PH-1001");
        assertThat(completed.getPaymentGatewayResponse()).contains("PayHere Webhook Success");

        // A duplicate webhook is accepted but does not change the payment
        mockMvc.perform(post("/payment/payhere/webhook")
                        .param("order_id", paymentCode)
                        .param("payment_id", "PH-1001")
                        .param("payhere_amount", "300.00")
                        .param("payhere_currency", "LKR")
                        .param("status_code", "2")
                        .param("md5sig", validSignature))
                .andExpect(status().isOk())
                .andExpect(content().string("OK"));
        assertThat(paymentRepository.findById(payment.getId()).orElseThrow().getPaymentStatus())
                .isEqualTo(Payment.PaymentStatus.COMPLETED);

        // Webhook without required parameters is rejected
        mockMvc.perform(post("/payment/payhere/webhook"))
                .andExpect(status().isOk())
                .andExpect(content().string("FAILED"));

        // A completed payment cannot be sent to the gateway again
        mockMvc.perform(post("/payment/payhere/initiate")
                        .session(session)
                        .param("paymentId", payment.getId().toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("This payment is already completed"));
    }

    @Test
    public void fullLoyaltyPaymentCompletesWithoutGatewayAndCannotBeChargedTwice()
            throws Exception {
        User customer = createCustomer("pyloy");
        Car car = createCar(customer);
        ParkingSlot slot = createSlot(new BigDecimal("100.00"));
        MockHttpSession session = login(customer.getUsername());
        Reservation reservation = bookThreeHourSlot(customer, session, slot, car, "2030-04-04");
        Payment payment = createPendingPayment(session, reservation);

        // 20 points x LKR 20 = LKR 400, enough to cover the LKR 300 payment
        loyaltyPointsRepository.save(new LoyaltyPoints(customer, 20L, "ADMIN_AWARDED"));

        mockMvc.perform(post("/payment/process")
                        .param("paymentId", payment.getId().toString())
                        .param("paymentMethod", "LOYALTY_POINTS")
                        .param("loyaltyPointsUsed", "15"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("User not logged in"));

        mockMvc.perform(post("/payment/process")
                        .session(session)
                        .param("paymentId", payment.getId().toString())
                        .param("paymentMethod", "BITCOIN"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Invalid payment method"));

        // 15 points cover LKR 300 exactly, so no gateway call is needed
        mockMvc.perform(post("/payment/process")
                        .session(session)
                        .param("paymentId", payment.getId().toString())
                        .param("paymentMethod", "LOYALTY_POINTS")
                        .param("loyaltyPointsUsed", "15"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.paymentStatus").value("COMPLETED"))
                .andExpect(jsonPath("$.finalAmount").value(0.00))
                .andExpect(jsonPath("$.message").value("Payment completed successfully!"))
                .andExpect(jsonPath("$.redirectUrl")
                        .value("/payment/success/" + payment.getId()));

        Payment completed = paymentRepository.findById(payment.getId()).orElseThrow();
        assertThat(completed.getPaymentStatus()).isEqualTo(Payment.PaymentStatus.COMPLETED);
        assertThat(completed.getPaymentMethod()).isEqualTo(Payment.PaymentMethod.LOYALTY_POINTS);
        assertThat(completed.getFinalAmount()).isEqualByComparingTo("0.00");
        assertThat(completed.getLoyaltyPointsUsed()).isEqualTo(15L);
        assertThat(completed.getPaymentGatewayResponse()).contains("Fully paid with loyalty points");

        LoyaltyPoints points = loyaltyPointsRepository
                .findFirstByUserOrderByCreatedAtDesc(customer).orElseThrow();
        assertThat(points.getRemainingPoints()).isEqualTo(5L);
        assertThat(points.getUsedPoints()).isEqualTo(15L);

        // A completed payment cannot be charged again and stays COMPLETED
        mockMvc.perform(post("/payment/process")
                        .session(session)
                        .param("paymentId", payment.getId().toString())
                        .param("paymentMethod", "CASH"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message", containsString("already completed")));

        Payment afterRetry = paymentRepository.findById(payment.getId()).orElseThrow();
        assertThat(afterRetry.getPaymentStatus()).isEqualTo(Payment.PaymentStatus.COMPLETED);
        assertThat(afterRetry.getPaymentMethod()).isEqualTo(Payment.PaymentMethod.LOYALTY_POINTS);
        assertThat(afterRetry.getPaymentGatewayResponse()).contains("Fully paid with loyalty points");
        assertThat(loyaltyPointsRepository.findFirstByUserOrderByCreatedAtDesc(customer)
                .orElseThrow().getRemainingPoints()).isEqualTo(5L);
    }

    @Test
    public void processPaymentRejectsAnotherCustomer() throws Exception {
        User customer = createCustomer("pyproc");
        Car car = createCar(customer);
        User other = createCustomer("pyproco");
        ParkingSlot slot = createSlot(new BigDecimal("100.00"));
        MockHttpSession session = login(customer.getUsername());
        MockHttpSession otherSession = login(other.getUsername());
        Reservation reservation = bookThreeHourSlot(customer, session, slot, car, "2030-04-05");
        Payment payment = createPendingPayment(session, reservation);

        loyaltyPointsRepository.save(new LoyaltyPoints(customer, 20L, "ADMIN_AWARDED"));

        // Another customer cannot process this payment, and nothing is charged
        mockMvc.perform(post("/payment/process")
                        .session(otherSession)
                        .param("paymentId", payment.getId().toString())
                        .param("paymentMethod", "LOYALTY_POINTS")
                        .param("loyaltyPointsUsed", "15"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Access denied"));

        Payment afterOther = paymentRepository.findById(payment.getId()).orElseThrow();
        assertThat(afterOther.getPaymentStatus()).isEqualTo(Payment.PaymentStatus.PENDING);
        assertThat(afterOther.getLoyaltyPointsUsed()).isZero();
        assertThat(loyaltyPointsRepository.findFirstByUserOrderByCreatedAtDesc(customer)
                .orElseThrow().getRemainingPoints()).isEqualTo(20L);

        // The owner can still process the same payment
        mockMvc.perform(post("/payment/process")
                        .session(session)
                        .param("paymentId", payment.getId().toString())
                        .param("paymentMethod", "LOYALTY_POINTS")
                        .param("loyaltyPointsUsed", "15"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.paymentStatus").value("COMPLETED"));

        assertThat(paymentRepository.findById(payment.getId()).orElseThrow().getPaymentStatus())
                .isEqualTo(Payment.PaymentStatus.COMPLETED);
    }

    @Test
    public void retryPaymentRejectsAnotherCustomer() throws Exception {
        DiscountCoupon coupon = new DiscountCoupon();
        coupon.setCouponCode(uniq("FULL"));
        coupon.setDescription("100 percent test coupon");
        coupon.setDiscountType(DiscountCoupon.DiscountType.PERCENTAGE);
        coupon.setDiscountValue(new BigDecimal("100"));
        coupon.setMinimumAmount(new BigDecimal("100.00"));
        coupon.setValidFrom(LocalDate.now().minusDays(1));
        coupon.setValidUntil(LocalDate.now().plusDays(30));
        coupon.setUsageLimit(5);
        coupon.setActive(true);
        coupon = discountCouponRepository.save(coupon);

        User customer = createCustomer("pyret");
        Car car = createCar(customer);
        User other = createCustomer("pyreto");
        ParkingSlot slot = createSlot(new BigDecimal("100.00"));
        MockHttpSession session = login(customer.getUsername());
        MockHttpSession otherSession = login(other.getUsername());
        Reservation reservation = bookThreeHourSlot(customer, session, slot, car, "2030-04-06");
        Payment payment = createPendingPayment(session, reservation);

        // Another customer cannot retry this payment
        mockMvc.perform(post("/payment/retry/" + payment.getId())
                        .session(otherSession)
                        .param("paymentMethod", "CASH")
                        .param("discountCode", coupon.getCouponCode()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/client/reservations?error=*"));

        Payment afterOther = paymentRepository.findById(payment.getId()).orElseThrow();
        assertThat(afterOther.getPaymentStatus()).isEqualTo(Payment.PaymentStatus.PENDING);
        assertThat(afterOther.getFinalAmount()).isEqualByComparingTo("300.00");

        // The owner can retry the same payment; a full coupon completes it without the gateway
        mockMvc.perform(post("/payment/retry/" + payment.getId())
                        .session(session)
                        .param("paymentMethod", "CASH")
                        .param("discountCode", coupon.getCouponCode()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/payment/success/" + payment.getId()));

        Payment completed = paymentRepository.findById(payment.getId()).orElseThrow();
        assertThat(completed.getPaymentStatus()).isEqualTo(Payment.PaymentStatus.COMPLETED);
        assertThat(completed.getFinalAmount()).isEqualByComparingTo("0.00");
    }
}
