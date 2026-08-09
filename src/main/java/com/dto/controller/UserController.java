package com.dto.controller;

import com.dto.dto.CreateUserDTO;
import com.dto.dto.UpdateUserDTO;
import com.dto.dto.UserResponseDTO;
import com.dto.service.UserService;
import jakarta.validation.Valid;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.slf4j.Logger;

import java.util.List;

/**
 * CONTROLLER — HTTP boundary of the application.
 *
 * This class ONLY works with DTOs — never Entities.
 * It delegates all business logic to the Service.
 *
 * Responsibilities:
 *   - Map HTTP verbs/paths to methods
 *   - Validate incoming request DTOs (@Valid)
 *   - Return appropriate HTTP status codes
 *   - Nothing else
 */
@RestController
@RequestMapping("/api/users")
public class UserController {
    private static final Logger log = LoggerFactory.getLogger(UserController.class);

    private final UserService userService;

    public UserController(UserService userService) {
        log.info("*** UserController constructor initialized with UserService: "+userService+" ***");
        this.userService = userService;
    }

    /**
     * POST /api/users
     * Receives CreateUserDTO → returns UserResponseDTO (201 Created)
     */
    @PostMapping
    public ResponseEntity<UserResponseDTO> createUser(@Valid @RequestBody CreateUserDTO dto) {
        log.info("*** UserController create user invoked ***");
        UserResponseDTO response = userService.createUser(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * GET /api/users
     * Returns a list of UserResponseDTO (200 OK)
     */
    @GetMapping
    public ResponseEntity<List<UserResponseDTO>> getAllUsers() {
        log.info("*** UserController getAllUsers invoked ***");
        return ResponseEntity.ok(userService.getAllUsers());
    }

    /**
     * GET /api/users/{id}
     * Returns a single UserResponseDTO (200 OK) or 404
     */
    @GetMapping("/{id}")
    public ResponseEntity<UserResponseDTO> getUserById(@PathVariable Long id) {
        log.info("*** UserController getUserById invoked by id: "+id+" ***");
        return ResponseEntity.ok(userService.getUserById(id));
    }

    /**
     * PUT /api/users/{id}
     * Receives UpdateUserDTO → returns updated UserResponseDTO (200 OK)
     */
    @PutMapping("/{id}")
    public ResponseEntity<UserResponseDTO> updateUser(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserDTO dto) {
        log.info("*** UserController updateUser invoked by id: "+id+" ***");
        return ResponseEntity.ok(userService.updateUser(id, dto));
    }

    /**
     * DELETE /api/users/{id}
     * Returns 204 No Content
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
        log.info("*** UserController deleteUser invoked by id: "+id+" ***");
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }
}