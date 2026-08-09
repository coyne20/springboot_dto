package com.dto.dto;

import org.slf4j.LoggerFactory;
import org.slf4j.Logger;

import java.time.LocalDateTime;
//import java.util.logging.Logger;

/**
 * DTO — Outbound response shape returned to the API caller.
 *
 * KEY POINT: 'passwordHash' is intentionally absent here.
 * The caller never sees the hashed password — the DTO acts as a filter.
 *
 * This class has no JPA annotations, no business logic.
 * It is a plain data carrier.
 */
public class UserResponseDTO {

    private static final Logger log = LoggerFactory.getLogger(UserResponseDTO.class);
    private Long id;
    private String name;
    private String email;
    private LocalDateTime createdAt;

    public UserResponseDTO() {}

    public UserResponseDTO(Long id, String name, String email, LocalDateTime createdAt) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    @Override
    public String toString() {
        return "UserResponseDTO{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", email='" + email + '\'' +
                ", createdAt=" + createdAt +
                '}';
    }
}