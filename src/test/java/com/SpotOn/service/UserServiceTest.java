package com.SpotOn.service;

import com.SpotOn.model.User;
import com.SpotOn.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    private User testUser;
    private BCryptPasswordEncoder passwordEncoder;

    @BeforeEach
    public void setUp() {
        // Setup password encoder
        passwordEncoder = new BCryptPasswordEncoder();

        // Create a test user
        testUser = new User();
        testUser.setId(1L);
        testUser.setUsername("john_doe");
        testUser.setEmail("john@example.com");
        testUser.setPassword(passwordEncoder.encode("password123"));
        testUser.setFullName("John Doe");
        testUser.setPhoneNumber("0771234567");
    }

    @Test
    public void testLoginUserSuccess() {
        // Arrange
        when(userRepository.findByUsername("john_doe")).thenReturn(Optional.of(testUser));

        // Act
        Optional<User> result = userService.loginUser("john_doe", "password123");

        // Assert
        assertThat(result).isPresent();
        assertThat(result.get().getUsername()).isEqualTo("john_doe");
        assertThat(result.get().getEmail()).isEqualTo("john@example.com");
        System.out.println("✓ Login Success Test PASSED");
    }

    @Test
    public void testLoginUserFailsWithWrongPassword() {
        // Arrange
        when(userRepository.findByUsername("john_doe")).thenReturn(Optional.of(testUser));

        // Act
        Optional<User> result = userService.loginUser("john_doe", "wrongpassword");

        // Assert
        assertThat(result).isEmpty();
        System.out.println("✓ Wrong Password Test PASSED");
    }

    @Test
    public void testLoginUserNotFound() {
        // Arrange
        when(userRepository.findByUsername("nonexistent")).thenReturn(Optional.empty());

        // Act
        Optional<User> result = userService.loginUser("nonexistent", "password123");

        // Assert
        assertThat(result).isEmpty();
        System.out.println("✓ User Not Found Test PASSED");
    }
}
