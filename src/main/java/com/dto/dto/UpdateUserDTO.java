package com.dto.dto;

import jakarta.validation.constraints.NotBlank;
import org.slf4j.LoggerFactory;
import org.slf4j.Logger;

//import java.util.logging.Logger;

/**
 * DTO — Inbound request shape for updating a user.
 *
 * Only allows updating 'name'. Email and password changes
 * would be separate, dedicated endpoints in a real application.
 */
public class UpdateUserDTO {

    private static final Logger log = LoggerFactory.getLogger(UpdateUserDTO.class);
    @NotBlank(message = "Name is required")
    private String name;

    private String email;

    private String password;

    public UpdateUserDTO() {}

    public UpdateUserDTO(String name) {
        this.name = name;
    }
    public UpdateUserDTO(String name, String email) {
        this.name = name;
        this.email = email;
    }
    public UpdateUserDTO(String name, String email, String password) {
        this.name = name;
        this.email = email;
        this.password = password;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    @Override
    public String toString() {
        return "UpdateUserDTO{" +
                "name='" + name + '\'' +
                ", email='" + email + '\'' +
                ", password='" + password + '\'' +
                '}';
    }
}
