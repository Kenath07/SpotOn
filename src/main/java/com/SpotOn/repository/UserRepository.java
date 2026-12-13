package com.SpotOn.repository;

import com.SpotOn.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    Optional<User> findByEmail(String email);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    boolean existsByPhoneNumber(String phoneNumber);

    // Search users by phone number (partial match)
    List<User> findByPhoneNumberContaining(String phoneNumber);

    // Find user by exact phone number
    Optional<User> findByPhoneNumber(String phoneNumber);
}
