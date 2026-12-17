package com.SpotOn;

import com.SpotOn.model.User;
import com.SpotOn.repository.UserRepository;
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

import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Integration tests for the admin area security: manager login session,
 * blocking of admin pages and APIs without a manager session, manager role
 * separation and logout.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class AdminSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    private static final AtomicInteger SEQ = new AtomicInteger(1);
    private static long phoneCounter = 7300000000L;

    private User createUser(String prefix, String role, String password) {
        String name = "adm" + prefix + SEQ.getAndIncrement();
        User user = new User(name, name + "@spoton.lk",
                encoder.encode(password), "Admin Test " + role, String.valueOf(phoneCounter++));
        user.setRole(role);
        return userRepository.save(user);
    }

    private MockHttpSession loginManager(User manager, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/admin/authenticate")
                        .param("username", manager.getUsername())
                        .param("password", password))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    @Test
    public void adminPagesAndApisRequireManagerLogin() throws Exception {
        mockMvc.perform(get("/admin/lot-manager/lots"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/login"));

        mockMvc.perform(get("/admin/reservation-manager/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/login"));

        mockMvc.perform(get("/api/admin/reservation-manager/dashboard"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Manager login required"));

        mockMvc.perform(get("/api/admin/reservation-manager/users"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Manager login required"));

        mockMvc.perform(post("/api/admin/reservation-manager/slots/1/block"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Manager login required"));
    }

    @Test
    public void customerSessionCannotAccessAdminArea() throws Exception {
        User customer = createUser("cust", "CUSTOMER", "password123");

        MvcResult login = mockMvc.perform(post("/login")
                        .param("username", customer.getUsername())
                        .param("password", "password123"))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
        assertThat(session.getAttribute("isAdmin")).isNotEqualTo(true);

        mockMvc.perform(get("/admin/lot-manager/lots").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/login"));

        mockMvc.perform(get("/api/admin/reservation-manager/dashboard").session(session))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Manager login required"));

        assertThat(session.getAttribute("isAdmin")).isNotEqualTo(true);
    }

    @Test
    public void lotManagerCanUseLotPagesButNotOtherManagerAreas() throws Exception {
        User manager = createUser("lotm", "LOT_MANAGER", "lotm123");

        MvcResult login = mockMvc.perform(post("/admin/authenticate")
                        .param("username", manager.getUsername())
                        .param("password", "lotm123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/lot-manager/dashboard"))
                .andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
        assertThat(session.getAttribute("isAdmin")).isEqualTo(true);
        assertThat(session.getAttribute("adminRole")).isEqualTo("LOT_MANAGER");

        mockMvc.perform(get("/admin/lot-manager/lots").session(session))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/lot-manager/lots"))
                .andExpect(model().attributeExists("lots"));

        // Lot manager cannot open finance manager pages
        mockMvc.perform(get("/admin/finance-manager").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/login"));

        // Lot manager cannot use reservation manager only APIs
        mockMvc.perform(post("/api/admin/reservation-manager/slots/1/block").session(session))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Admin not authenticated"));

        mockMvc.perform(post("/admin/cleanup-expired-blocks").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string("Expired blocks cleaned up successfully"));
    }

    @Test
    public void reservationManagerCanUseReservationManagerApi() throws Exception {
        User manager = createUser("resm", "RESERVATION_MANAGER", "resm123");

        MvcResult login = mockMvc.perform(post("/admin/authenticate")
                        .param("username", manager.getUsername())
                        .param("password", "resm123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/reservation-manager/dashboard"))
                .andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
        assertThat(session.getAttribute("adminRole")).isEqualTo("RESERVATION_MANAGER");

        mockMvc.perform(get("/api/admin/reservation-manager/dashboard").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.parkingLots").isArray());

        mockMvc.perform(post("/api/admin/reservation-manager/cleanup/expired-blocks")
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        mockMvc.perform(get("/admin/lot-manager/lots").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/login"));
    }

    @Test
    public void adminLogoutInvalidatesManagerSession() throws Exception {
        User manager = createUser("admo", "LOT_MANAGER", "admo123");
        MockHttpSession session = loginManager(manager, "admo123");

        mockMvc.perform(get("/admin/logout").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/login"));

        assertThat(session.isInvalid()).isTrue();

        mockMvc.perform(get("/admin/lot-manager/lots"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/login"));
    }
}
