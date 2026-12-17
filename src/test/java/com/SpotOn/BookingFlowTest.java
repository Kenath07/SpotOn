package com.SpotOn;

import com.SpotOn.model.Car;
import com.SpotOn.model.LotPricing;
import com.SpotOn.model.ParkingLot;
import com.SpotOn.model.ParkingSlot;
import com.SpotOn.model.ParkingSlot.SlotSection;
import com.SpotOn.model.ParkingSlot.SlotStatus;
import com.SpotOn.model.Reservation;
import com.SpotOn.model.User;
import com.SpotOn.repository.LotPricingRepository;
import com.SpotOn.repository.ParkingLotRepository;
import com.SpotOn.repository.ParkingSlotRepository;
import com.SpotOn.repository.ReservationRepository;
import com.SpotOn.repository.UserRepository;
import com.SpotOn.repository.VehicleRepository;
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
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests for the client booking flow: create, list, view,
 * reschedule, cancel, temporary slot block and access rules.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class BookingFlowTest {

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

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    private static final AtomicInteger SEQ = new AtomicInteger(1);
    private static long phoneCounter = 7100000000L;

    private String uniq(String prefix) {
        return prefix + SEQ.getAndIncrement();
    }

    private String nextPhone() {
        return String.valueOf(phoneCounter++);
    }

    private User createCustomer(String prefix) {
        String name = uniq(prefix);
        User user = new User(name, name + "@example.com",
                encoder.encode("password123"), "Booking User", nextPhone());
        user.setRole("CUSTOMER");
        return userRepository.save(user);
    }

    private Car createCar(User owner) {
        return vehicleRepository.save(
                new Car(owner, uniq("BK-"), "Toyota", "Vitz", "Red", 2020));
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
                new ParkingLot(uniq("Booking Lot "), uniq("Booking Road "),
                        "Level 1", "test lot", 2));
        ParkingSlot slot = parkingSlotRepository.save(
                new ParkingSlot(lot, uniq("BK-S"), SlotSection.BLOCK_A, 1, 1));
        lotPricingRepository.save(new LotPricing(lot, false, rate));
        return slot;
    }

    private String bookingBody(ParkingSlot slot, Car car, String start, String end) {
        return """
                {"parkingSlotId":%d,"vehicleId":%d,"startTime":"%s","endTime":"%s"}
                """.formatted(slot.getId(), car.getId(), start, end);
    }

    @Test
    public void customerCanCreateListAndViewOwnBooking() throws Exception {
        User customer = createCustomer("bkown");
        Car car = createCar(customer);
        User other = createCustomer("bkoth");
        ParkingSlot slot = createSlot(new BigDecimal("100.00"));
        String start = "2030-01-01T09:00:00";
        String end = "2030-01-01T12:00:00";

        // Login is required to create or list bookings
        mockMvc.perform(post("/api/client/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingBody(slot, car, start, end)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));

        mockMvc.perform(get("/api/client/reservations"))
                .andExpect(status().isUnauthorized());

        MockHttpSession session = login(customer.getUsername());
        MockHttpSession otherSession = login(other.getUsername());

        mockMvc.perform(post("/api/client/reservations")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingBody(slot, car, start, end)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.reservation.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.reservation.estimatedCost").value(300.00))
                .andExpect(jsonPath("$.reservation.reservationCode").isNotEmpty());

        Reservation reservation = reservationRepository
                .findByUserIdOrderByCreatedAtDesc(customer.getId()).get(0);

        ParkingSlot savedSlot = parkingSlotRepository.findById(slot.getId()).orElseThrow();
        assertThat(savedSlot.getSlotStatus()).isEqualTo(SlotStatus.RESERVED);
        assertThat(savedSlot.getIsBlocked()).isFalse();

        mockMvc.perform(get("/api/client/reservations").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(reservation.getId().intValue()))
                .andExpect(jsonPath("$[0].reservationCode").value(reservation.getReservationCode()));

        mockMvc.perform(get("/api/client/reservations/" + reservation.getId()).session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(reservation.getId().intValue()))
                .andExpect(jsonPath("$.parkingSlotId").value(slot.getId().intValue()))
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        mockMvc.perform(get("/api/client/reservations/" + reservation.getId()).session(otherSession))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/client/reservations/" + reservation.getId()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    public void bookingAReservedSlotIsRejected() throws Exception {
        User customer = createCustomer("bkdup");
        Car car = createCar(customer);
        ParkingSlot slot = createSlot(new BigDecimal("100.00"));
        MockHttpSession session = login(customer.getUsername());

        mockMvc.perform(post("/api/client/reservations")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingBody(slot, car, "2030-01-02T09:00:00", "2030-01-02T12:00:00")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        mockMvc.perform(post("/api/client/reservations")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingBody(slot, car, "2030-01-02T10:00:00", "2030-01-02T13:00:00")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Parking slot is not available for reservation"));

        assertThat(reservationRepository.findByUserIdOrderByCreatedAtDesc(customer.getId()))
                .hasSize(1);
    }

    @Test
    public void bookingWithAnotherUsersVehicleIsRejected() throws Exception {
        User owner = createCustomer("bkveh");
        Car ownerCar = createCar(owner);
        User other = createCustomer("bkveho");
        ParkingSlot slot = createSlot(new BigDecimal("100.00"));
        MockHttpSession otherSession = login(other.getUsername());

        mockMvc.perform(post("/api/client/reservations")
                        .session(otherSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingBody(slot, ownerCar, "2030-01-03T09:00:00", "2030-01-03T12:00:00")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Vehicle does not belong to the user"));

        ParkingSlot savedSlot = parkingSlotRepository.findById(slot.getId()).orElseThrow();
        assertThat(savedSlot.getSlotStatus()).isEqualTo(SlotStatus.AVAILABLE);
        assertThat(reservationRepository.findByUserIdOrderByCreatedAtDesc(other.getId())).isEmpty();
    }

    @Test
    public void customerCanCancelOnlyOwnBooking() throws Exception {
        User customer = createCustomer("bkcanc");
        Car car = createCar(customer);
        User other = createCustomer("bkanco");
        ParkingSlot slot = createSlot(new BigDecimal("100.00"));
        MockHttpSession session = login(customer.getUsername());
        MockHttpSession otherSession = login(other.getUsername());

        mockMvc.perform(post("/api/client/reservations")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingBody(slot, car, "2030-02-01T09:00:00", "2030-02-01T12:00:00")))
                .andExpect(status().isOk());

        Reservation reservation = reservationRepository
                .findByUserIdOrderByCreatedAtDesc(customer.getId()).get(0);

        // Another customer cannot cancel this booking
        mockMvc.perform(post("/api/client/reservations/" + reservation.getId() + "/cancel")
                        .session(otherSession))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("You can only cancel your own reservations"));

        assertThat(reservationRepository.findById(reservation.getId()).orElseThrow().getStatus())
                .isEqualTo(Reservation.ReservationStatus.CONFIRMED);
        assertThat(parkingSlotRepository.findById(slot.getId()).orElseThrow().getSlotStatus())
                .isEqualTo(SlotStatus.RESERVED);

        // Owner cancels and the slot becomes free again
        mockMvc.perform(post("/api/client/reservations/" + reservation.getId() + "/cancel")
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        assertThat(reservationRepository.findById(reservation.getId()).orElseThrow().getStatus())
                .isEqualTo(Reservation.ReservationStatus.CANCELLED);
        assertThat(parkingSlotRepository.findById(slot.getId()).orElseThrow().getSlotStatus())
                .isEqualTo(SlotStatus.AVAILABLE);
    }

    @Test
    public void ownerCanRescheduleAndPriceIsRecalculated() throws Exception {
        User customer = createCustomer("bkres");
        Car car = createCar(customer);
        User other = createCustomer("bkreso");
        ParkingSlot slot = createSlot(new BigDecimal("100.00"));
        MockHttpSession session = login(customer.getUsername());
        MockHttpSession otherSession = login(other.getUsername());

        mockMvc.perform(post("/api/client/reservations")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingBody(slot, car, "2030-03-01T09:00:00", "2030-03-01T12:00:00")))
                .andExpect(status().isOk());

        Reservation reservation = reservationRepository
                .findByUserIdOrderByCreatedAtDesc(customer.getId()).get(0);

        String newTimes = """
                {"vehicleId":%d,"startTime":"2030-03-01T10:00:00","endTime":"2030-03-01T14:00:00"}
                """.formatted(car.getId());

        // Another customer cannot edit this booking
        mockMvc.perform(put("/api/client/reservations/" + reservation.getId())
                        .session(otherSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(newTimes))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("You can only edit your own reservations"));

        // Owner reschedules: 4 hours x 100 = 400
        mockMvc.perform(put("/api/client/reservations/" + reservation.getId())
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(newTimes))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.reservation.startTime").value("2030-03-01T10:00:00"))
                .andExpect(jsonPath("$.reservation.estimatedCost").value(400.00));

        // Price calculation for 2.5 hours rounds up to 3 hours = 300
        String priceBody = """
                {"slotId":%d,"startTime":"2030-03-05T10:00:00","endTime":"2030-03-05T12:30:00"}
                """.formatted(slot.getId());
        mockMvc.perform(post("/api/client/reservations/calculate-price")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(priceBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estimatedCost").value(300.00))
                .andExpect(jsonPath("$.hourlyRate").value(100.00))
                .andExpect(jsonPath("$.isVip").value(false));
    }

    @Test
    public void temporarySlotBlockRequiresLoginAndRespectsOwner() throws Exception {
        User first = createCustomer("bkblk");
        Car firstCar = createCar(first);
        User second = createCustomer("bkblko");
        Car secondCar = createCar(second);
        ParkingSlot slot = createSlot(new BigDecimal("100.00"));
        MockHttpSession firstSession = login(first.getUsername());
        MockHttpSession secondSession = login(second.getUsername());

        mockMvc.perform(post("/api/client/reservations/slots/" + slot.getId() + "/block"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));

        mockMvc.perform(post("/api/client/reservations/slots/" + slot.getId() + "/block")
                        .session(firstSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        ParkingSlot blocked = parkingSlotRepository.findById(slot.getId()).orElseThrow();
        assertThat(blocked.getIsBlocked()).isTrue();
        assertThat(blocked.getSlotStatus()).isEqualTo(SlotStatus.BLOCKED);

        // Another customer cannot block or book the slot while it is blocked
        mockMvc.perform(post("/api/client/reservations/slots/" + slot.getId() + "/block")
                        .session(secondSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(false));

        mockMvc.perform(post("/api/client/reservations")
                        .session(secondSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingBody(slot, secondCar,
                                "2030-03-10T09:00:00", "2030-03-10T12:00:00")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        // The customer who blocked the slot can still book it
        mockMvc.perform(post("/api/client/reservations")
                        .session(firstSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingBody(slot, firstCar,
                                "2030-03-10T09:00:00", "2030-03-10T12:00:00")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        ParkingSlot reserved = parkingSlotRepository.findById(slot.getId()).orElseThrow();
        assertThat(reserved.getSlotStatus()).isEqualTo(SlotStatus.RESERVED);
        assertThat(reserved.getIsBlocked()).isFalse();
    }
}
