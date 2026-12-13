package com.SpotOn;

import com.SpotOn.model.Car;
import com.SpotOn.model.LotPricing;
import com.SpotOn.model.ParkingLot;
import com.SpotOn.model.ParkingSlot;
import com.SpotOn.model.ParkingSlot.SlotSection;
import com.SpotOn.model.Payment;
import com.SpotOn.model.Reservation;
import com.SpotOn.model.User;
import com.SpotOn.repository.LotPricingRepository;
import com.SpotOn.repository.ParkingLotRepository;
import com.SpotOn.repository.ParkingSlotRepository;
import com.SpotOn.repository.PaymentRepository;
import com.SpotOn.repository.ReservationRepository;
import com.SpotOn.repository.UserRepository;
import com.SpotOn.repository.VehicleRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * System-level tests. They start the full Spring context and use a real
 * database (spoton_test), so controller, service, JPA and template layers
 * are tested together.
 *
 * Run with: mvn test -Dtest=IntegrationFlowTest
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class IntegrationFlowTest {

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

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    private static long phoneCounter = 7000000000L;

    private String nextPhone() {
        return String.valueOf(phoneCounter++);
    }

    @Test
    public void landingPageLoads() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("client/index"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("SpotOn")));
    }

    @Test
    public void clientCanRegisterAndThenLogin() throws Exception {
        mockMvc.perform(post("/api/register")
                        .param("username", "testclient")
                        .param("email", "testclient@example.com")
                        .param("password", "password123")
                        .param("fullName", "Test Client")
                        .param("phoneNumber", "0779999999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        assertThat(userRepository.findByUsername("testclient")).isPresent();

        MvcResult login = mockMvc.perform(post("/login")
                        .param("username", "testclient")
                        .param("password", "password123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"))
                .andReturn();

        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
        assertThat(session).isNotNull();
        assertThat(session.getAttribute("userId")).isNotNull();
    }

    @Test
    public void wrongPasswordIsRejected() throws Exception {
        User customer = new User("wrongpass", "wrongpass@example.com",
                encoder.encode("password123"), "Wrong Pass", "0779999998");
        userRepository.save(customer);

        mockMvc.perform(post("/login")
                        .param("username", "wrongpass")
                        .param("password", "bad-password"))
                .andExpect(status().isOk())
                .andExpect(view().name("client/index"))
                .andExpect(model().attributeExists("errorMessage"));
    }

    @Test
    public void managerLoginUsesDatabaseAccount() throws Exception {
        User manager = new User("finm", "finm@spoton.lk",
                encoder.encode("finm123"), "Finance Manager", "0770000004");
        manager.setRole("FINANCE_MANAGER");
        userRepository.save(manager);

        MvcResult result = mockMvc.perform(post("/admin/authenticate")
                        .param("username", "finm")
                        .param("password", "finm123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/finance-manager/dashboard"))
                .andReturn();

        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
        assertThat(session.getAttribute("isAdmin")).isEqualTo(true);
        assertThat(session.getAttribute("adminRole")).isEqualTo("FINANCE_MANAGER");
    }

    @Test
    public void managerLoginFailsWithWrongPassword() throws Exception {
        User manager = new User("supm", "supm@spoton.lk",
                encoder.encode("supm123"), "Support Manager", "0770000005");
        manager.setRole("SUPPORT_MANAGER");
        userRepository.save(manager);

        mockMvc.perform(post("/admin/authenticate")
                        .param("username", "supm")
                        .param("password", "wrong123"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/login"))
                .andExpect(model().attributeExists("error"));
    }

    @Test
    public void customerAccountCannotUseManagerLogin() throws Exception {
        User customer = new User("notmanager", "notmanager@example.com",
                encoder.encode("password123"), "Not Manager", "0779999997");
        customer.setRole("CUSTOMER");
        userRepository.save(customer);

        mockMvc.perform(post("/admin/authenticate")
                        .param("username", "notmanager")
                        .param("password", "password123"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/login"));
    }

    @Test
    public void dashboardRedirectsWhenNotLoggedIn() throws Exception {
        mockMvc.perform(get("/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));
    }

    @Test
    public void adminLoginPageLoads() throws Exception {
        mockMvc.perform(get("/admin/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/login"));
    }

    @Test
    public void vehicleManagerPagesShowRealVehicles() throws Exception {
        User manager = new User("vehm", "vehm@spoton.lk", encoder.encode("vehm123"),
                "Vehicle Manager", nextPhone());
        manager.setRole("VEHICLE_MANAGER");
        userRepository.save(manager);

        User owner = new User("vowner", "vowner@example.com", encoder.encode("password123"),
                "Vehicle Owner", nextPhone());
        owner.setRole("CUSTOMER");
        userRepository.save(owner);

        vehicleRepository.save(new Car(owner, "VM-1111", "Nissan", "Leaf", "White", 2021));

        MvcResult login = mockMvc.perform(post("/admin/authenticate")
                        .param("username", "vehm")
                        .param("password", "vehm123"))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);

        mockMvc.perform(get("/admin/vehicle-manager/dashboard").session(session))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/vehicle-manager/dashboard"))
                .andExpect(model().attributeExists("totalVehicles"))
                .andExpect(model().attributeExists("recentVehicles"));

        mockMvc.perform(get("/admin/vehicle-manager/vehicles").session(session))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/vehicle-manager/vehicles"))
                .andExpect(model().attributeExists("vehicles"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("VM-1111")));
    }

    @Test
    public void bookingPaymentAndEarlyExitRefundFlow() throws Exception {
        User customer = new User("flowuser", "flowuser@example.com", encoder.encode("password123"),
                "Flow User", nextPhone());
        customer.setRole("CUSTOMER");
        userRepository.save(customer);

        Car car = new Car(customer, "FL-2001", "Toyota", "Vitz", "Red", 2020);
        vehicleRepository.save(car);

        ParkingLot lot = new ParkingLot("Flow Test Lot", "Flow Road", "Level 1", "test lot", 2);
        parkingLotRepository.save(lot);

        ParkingSlot slot = parkingSlotRepository.save(
                new ParkingSlot(lot, "FL-R1-C1", SlotSection.BLOCK_A, 1, 1));
        lotPricingRepository.save(new LotPricing(lot, false, new BigDecimal("100.00")));

        MvcResult login = mockMvc.perform(post("/login")
                        .param("username", "flowuser")
                        .param("password", "password123"))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);

        String booking = """
                {"parkingSlotId":%d,"vehicleId":%d,"startTime":"2030-01-01T09:00:00","endTime":"2030-01-01T12:00:00"}
                """.formatted(slot.getId(), car.getId());

        mockMvc.perform(post("/api/client/reservations")
                        .session(session)
                        .contentType("application/json")
                        .content(booking))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        Reservation reservation = reservationRepository.findByUserIdOrderByCreatedAtDesc(customer.getId()).get(0);
        assertThat(reservation).isNotNull();

        // Opening the checkout page creates the payment
        mockMvc.perform(get("/payment/checkout/" + reservation.getId()).session(session))
                .andExpect(status().isOk());

        Payment payment = paymentRepository.findByReservationId(reservation.getId()).orElseThrow();
        assertThat(payment.getPaymentStatus()).isEqualTo(Payment.PaymentStatus.PENDING);

        mockMvc.perform(post("/payment/process")
                        .session(session)
                        .param("paymentId", payment.getId().toString())
                        .param("paymentMethod", "CASH"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.paymentStatus").value("COMPLETED"));

        // The same payment cannot be charged twice
        mockMvc.perform(post("/payment/process")
                        .session(session)
                        .param("paymentId", payment.getId().toString())
                        .param("paymentMethod", "CASH"))
                .andExpect(status().isBadRequest());

        String qrCode = reservationRepository.findById(reservation.getId()).orElseThrow().getQrCode();

        mockMvc.perform(post("/api/mobile/qr/start")
                        .contentType("application/json")
                        .content("{\"qrCode\":\"" + qrCode + "\",\"action\":\"START\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        // Prepaid 300, used 1 hour (100): a refund of 200 is expected
        mockMvc.perform(post("/api/mobile/qr/end")
                        .contentType("application/json")
                        .content("{\"qrCode\":\"" + qrCode + "\",\"action\":\"END\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.requiresPayment").value(false))
                .andExpect(jsonPath("$.refundAmount").value(200.00));

        Payment afterRefund = paymentRepository.findById(payment.getId()).orElseThrow();
        assertThat(afterRefund.getRefundAmount()).isEqualByComparingTo("200.00");
        assertThat(afterRefund.getFinalAmount()).isEqualByComparingTo("100.00");
        assertThat(reservationRepository.findById(reservation.getId()).orElseThrow().getStatus())
                .isEqualTo(Reservation.ReservationStatus.COMPLETED);
    }
}
