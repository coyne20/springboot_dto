package com.dto.repository;

import com.dto.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * REPOSITORY — Spring Data JPA interface.
 *
 * Works exclusively with Entity objects (User), never DTOs.
 * Spring auto-generates all SQL at runtime — no implementation needed.
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    // Spring derives: SELECT * FROM users WHERE email = ?
    Optional<User> findByEmail(String email);

    // Spring derives: SELECT COUNT(*) > 0 FROM users WHERE email = ?
    boolean existsByEmail(String email);
}

