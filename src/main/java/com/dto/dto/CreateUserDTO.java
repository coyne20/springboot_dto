package com.dto.dto;

import com.dto.controller.UserController;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.slf4j.LoggerFactory;
import org.slf4j.Logger;

/**
 * DTO — Inbound request shape for creating a user.
 *
 * This is what the Controller receives from the HTTP request body.
 * Notice: it has 'password' (plain text), NOT 'passwordHash'.
 * The Service is responsible for hashing it before saving to the Entity.
 *
 * Validation annotations live here — not on the Entity.
 */
public class CreateUserDTO {

    private static final Logger log = LoggerFactory.getLogger(CreateUserDTO.class);

    @NotBlank(message = "Name is required")
    private String name;

    @NotBlank(message = "Email is required")
    @Email(message = "Must be a valid email address")
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 8, message = "Password must be at least 8 characters")
    private String password;

    public CreateUserDTO() {}

    public CreateUserDTO(String name, String email, String password) {
        this.name = name;
        this.email = email;
        this.password = password;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    @Override
    public String toString() {
        return "CreateUserDTO{" +
                "name='" + name + '\'' +
                ", email='" + email + '\'' +
                ", password='" + password + '\'' +
                '}';
    }
}