package com.dto.mapper;

import com.dto.dto.CreateUserDTO;
import com.dto.dto.UpdateUserDTO;
import com.dto.dto.UserResponseDTO;
import com.dto.entity.User;
import org.slf4j.LoggerFactory;
import org.slf4j.Logger;
import org.springframework.stereotype.Component;

//import java.util.logging.Logger;

/**
 * MAPPER — Converts between DTOs and Entities.
 *
 * Keeping mapping logic here (rather than in the Service) keeps each class
 * focused on a single responsibility. The Service calls the Mapper;
 * it doesn't manually map fields itself.
 *
 * In larger projects, MapStruct generates this boilerplate automatically.
 */
@Component
public class UserMapper {

    private static final Logger log = LoggerFactory.getLogger(UserMapper.class);
    /**
     * DTO → Entity: used when CREATING a new user.
     * Note: passwordHash is set separately in the Service (after hashing).
     */
    public User toEntity(CreateUserDTO dto, String passwordHash) {
        log.info("*** UserMapper -> toEntity ***");
        return new User(dto.getName(), dto.getEmail(), passwordHash);
    }

    /**
     * Entity → Response DTO: used when RETURNING data to the caller.
     * passwordHash is intentionally NOT mapped — the caller never sees it.
     */
    public UserResponseDTO toResponseDTO(User user) {
        log.info("*** UserMapper -> toResponseDTO ***");
        return new UserResponseDTO(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getCreatedAt()
        );
    }
}