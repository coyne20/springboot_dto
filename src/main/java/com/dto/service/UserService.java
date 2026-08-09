package com.dto.service;

import com.dto.dto.CreateUserDTO;
import com.dto.dto.UpdateUserDTO;
import com.dto.dto.UserResponseDTO;
import com.dto.entity.User;
import com.dto.exception.DuplicateResourceException;
import com.dto.exception.ResourceNotFoundException;
import com.dto.mapper.UserMapper;
import com.dto.repository.UserRepository;
import org.slf4j.LoggerFactory;
import org.slf4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * SERVICE — The heart of the application. All business logic lives here.
 *
 * This layer is the ONLY place where DTO ↔ Entity conversion happens.
 * The Controller only ever sees DTOs.
 * The Repository only ever sees Entities.
 * The Service bridges the two.
 *
 * Flow summary:
 *   CREATE:  Controller → CreateUserDTO → Service → Entity → Repository → DB
 *   READ:    DB → Repository → Entity → Service → UserResponseDTO → Controller
 */
@Service
@Transactional
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);
    private final UserRepository userRepository;
    private final UserMapper userMapper;

    public UserService(UserRepository userRepository, UserMapper userMapper) {
        this.userRepository = userRepository;
        this.userMapper = userMapper;
    }

    // -------------------------------------------------------------------------
    // CREATE
    // Receives a CreateUserDTO, validates business rules, converts to Entity,
    // persists it, then returns a UserResponseDTO (never the raw Entity).
    // -------------------------------------------------------------------------
    public UserResponseDTO createUser(CreateUserDTO dto) {
        // Business rule: no duplicate emails
        log.info("*** UserService::createUser ***");
        if (userRepository.existsByEmail(dto.getEmail())) {
            throw new DuplicateResourceException(
                    "A user with email '" + dto.getEmail() + "' already exists."
            );
        }

        // In production: use BCryptPasswordEncoder.encode(dto.getPassword())
        String passwordHash = "[hashed]" + dto.getPassword();

        // DTO → Entity (via Mapper)
        User user = userMapper.toEntity(dto, passwordHash);

        // Entity → Database (via Repository)
        User saved = userRepository.save(user);

        // Entity → Response DTO
        return userMapper.toResponseDTO(saved);
    }

    // -------------------------------------------------------------------------
    // READ ALL
    // -------------------------------------------------------------------------
    @Transactional(readOnly = true)
    public List<UserResponseDTO> getAllUsers() {
        log.info("*** UserService::getAllUsers ***");
        return userRepository.findAll()
                .stream()
                .map(userMapper::toResponseDTO) // Entity → DTO for each item
                .collect(Collectors.toList());
    }

    // -------------------------------------------------------------------------
    // READ ONE
    // -------------------------------------------------------------------------
    @Transactional(readOnly = true)
    public UserResponseDTO getUserById(Long id) {
        log.info("*** UserService::getUserById ***");
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));

        return userMapper.toResponseDTO(user);
    }

    // -------------------------------------------------------------------------
    // UPDATE
    // Receives an UpdateUserDTO, loads the Entity, applies changes, saves.
    // Returns the updated UserResponseDTO.
    // -------------------------------------------------------------------------
    public UserResponseDTO updateUser(Long id, UpdateUserDTO dto) {
        log.info("*** UserService::updateUser ***");
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));

        // Apply only the fields allowed to change (from the UpdateUserDTO)
        user.setName(dto.getName());
        user.setEmail(dto.getEmail());
        user.setPasswordHash(dto.getPassword());

        // JPA dirty-checking: no explicit save() needed, but calling it is clear
        User updated = userRepository.save(user);

        return userMapper.toResponseDTO(updated);
    }

    // -------------------------------------------------------------------------
    // DELETE
    // -------------------------------------------------------------------------
    public void deleteUser(Long id) {
        log.info("*** UserService::deleteUser ***");
        if (!userRepository.existsById(id)) {
            throw new ResourceNotFoundException("User not found with id: " + id);
        }
        userRepository.deleteById(id);
    }
}