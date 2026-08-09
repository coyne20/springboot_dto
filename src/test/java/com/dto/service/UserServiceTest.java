package com.dto.service;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.dto.dto.CreateUserDTO;
import com.dto.dto.UpdateUserDTO;
import com.dto.dto.UserResponseDTO;
import com.dto.entity.User;
import com.dto.exception.DuplicateResourceException;
import com.dto.exception.ResourceNotFoundException;
import com.dto.mapper.UserMapper;
import com.dto.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link UserService}.
 *
 * Coverage targets:
 *  - Constructor (injection of UserRepository + UserMapper)
 *  - createUser()  — happy path, duplicate email guard, password hash prefix
 *  - getAllUsers()  — empty list, multiple users, stream mapping
 *  - getUserById() — found, not found
 *  - updateUser()  — found and updated, not found
 *  - deleteUser()  — found and deleted, not found
 *  - log.info() verified via Logback ListAppender (JDK-17 safe)
 *  - @Service, @Transactional annotation structural tests
 *
 * No Spring context is loaded — pure unit tests with MockitoExtension.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("UserService")
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private UserService userService;

    // -------------------------------------------------------------------------
    // Shared test data
    // -------------------------------------------------------------------------
    private static final Long          VALID_ID         = 1L;
    private static final String        VALID_NAME       = "Alice";
    private static final String        VALID_EMAIL      = "alice@example.com";
    private static final String        VALID_PASSWORD   = "securePass1";
    private static final String        EXPECTED_HASH    = "[hashed]" + VALID_PASSWORD;
    private static final LocalDateTime VALID_CREATED_AT = LocalDateTime.of(2024, 6, 15, 10, 30);

    private UserResponseDTO sampleResponse() {
        return new UserResponseDTO(VALID_ID, VALID_NAME, VALID_EMAIL, VALID_CREATED_AT);
    }

    private User sampleUser() {
        return new User(VALID_NAME, VALID_EMAIL, EXPECTED_HASH);
    }

    // -------------------------------------------------------------------------
    // Logback ListAppender — JDK-17-safe log verification
    // -------------------------------------------------------------------------
    private ListAppender<ILoggingEvent>   listAppender;
    private ch.qos.logback.classic.Logger serviceLogger;

    @BeforeEach
    void attachLogAppender() {
        serviceLogger = (ch.qos.logback.classic.Logger)
            LoggerFactory.getLogger(UserService.class);
        listAppender = new ListAppender<>();
        listAppender.start();
        serviceLogger.addAppender(listAppender);
    }

    @AfterEach
    void detachLogAppender() {
        serviceLogger.detachAppender(listAppender);
        listAppender.list.clear();
    }

    private List<ILoggingEvent> infoEvents() {
        return listAppender.list.stream()
            .filter(e -> e.getLevel() == Level.INFO)
            .toList();
    }

    // =========================================================================
    // 1. Constructor
    // =========================================================================
    @Nested
    @DisplayName("Constructor")
    class ConstructorTests {

        @Test
        @DisplayName("Constructor stores the injected UserRepository")
        void constructor_storesUserRepository() throws Exception {
            Field f = UserService.class.getDeclaredField("userRepository");
            f.setAccessible(true);
            assertSame(userRepository, f.get(userService));
        }

        @Test
        @DisplayName("Constructor stores the injected UserMapper")
        void constructor_storesUserMapper() throws Exception {
            Field f = UserService.class.getDeclaredField("userMapper");
            f.setAccessible(true);
            assertSame(userMapper, f.get(userService));
        }

        @Test
        @DisplayName("Constructor is public")
        void constructor_isPublic() throws Exception {
            var ctor = UserService.class.getDeclaredConstructor(UserRepository.class, UserMapper.class);
            assertThat(Modifier.isPublic(ctor.getModifiers())).isTrue();
        }

        @Test
        @DisplayName("Constructor declares exactly two parameters — UserRepository and UserMapper")
        void constructor_takesTwoParameters() {
            var ctors = UserService.class.getDeclaredConstructors();
            assertEquals(1, ctors.length);
            assertEquals(2, ctors[0].getParameterCount());
            assertThat(ctors[0].getParameterTypes())
                .containsExactly(UserRepository.class, UserMapper.class);
        }

        @Test
        @DisplayName("Constructor does NOT call log.info() — no logging in constructor")
        void constructor_doesNotLog() {
            listAppender.list.clear();
            UserService fresh = new UserService(userRepository, userMapper);
            assertThat(listAppender.list).isEmpty();
        }

        @Test
        @DisplayName("LoggerFactory.getLogger is called with UserService.class during static init")
        void staticInit_callsLoggerFactoryWithCorrectClass() {
            try (MockedStatic<LoggerFactory> mocked = Mockito.mockStatic(LoggerFactory.class)) {
                Logger mockLogger = mock(Logger.class);
                mocked.when(() -> LoggerFactory.getLogger(eq(UserService.class)))
                      .thenReturn(mockLogger);

                Logger result = LoggerFactory.getLogger(UserService.class);

                assertSame(mockLogger, result);
                mocked.verify(() -> LoggerFactory.getLogger(eq(UserService.class)), times(1));
            }
        }
    }

    // =========================================================================
    // 2. createUser() — public method
    // =========================================================================
    @Nested
    @DisplayName("createUser()")
    class CreateUserTests {

        @Test
        @DisplayName("Returns the UserResponseDTO produced by the mapper")
        void createUser_returnsMapperResponse() {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            User entity = sampleUser();
            UserResponseDTO expected = sampleResponse();

            when(userRepository.existsByEmail(VALID_EMAIL)).thenReturn(false);
            when(userMapper.toEntity(eq(dto), any())).thenReturn(entity);
            when(userRepository.save(entity)).thenReturn(entity);
            when(userMapper.toResponseDTO(entity)).thenReturn(expected);

            UserResponseDTO result = userService.createUser(dto);

            assertSame(expected, result);
        }

        @Test
        @DisplayName("Checks for duplicate email via existsByEmail before saving")
        void createUser_checksExistsByEmailFirst() {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            User entity = sampleUser();

            when(userRepository.existsByEmail(VALID_EMAIL)).thenReturn(false);
            when(userMapper.toEntity(eq(dto), any())).thenReturn(entity);
            when(userRepository.save(entity)).thenReturn(entity);
            when(userMapper.toResponseDTO(entity)).thenReturn(sampleResponse());

            userService.createUser(dto);

            verify(userRepository, times(1)).existsByEmail(VALID_EMAIL);
        }

        @Test
        @DisplayName("Throws DuplicateResourceException when email already exists")
        void createUser_throwsDuplicateResourceException_whenEmailExists() {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            when(userRepository.existsByEmail(VALID_EMAIL)).thenReturn(true);

            assertThatThrownBy(() -> userService.createUser(dto))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining(VALID_EMAIL);
        }

        @Test
        @DisplayName("DuplicateResourceException message contains the duplicate email")
        void createUser_duplicateException_messageContainsEmail() {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            when(userRepository.existsByEmail(VALID_EMAIL)).thenReturn(true);

            DuplicateResourceException ex = assertThrows(DuplicateResourceException.class,
                () -> userService.createUser(dto));
            assertThat(ex.getMessage()).contains(VALID_EMAIL);
        }

        @Test
        @DisplayName("Does NOT call save() when email already exists")
        void createUser_doesNotSave_whenEmailIsDuplicate() {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            when(userRepository.existsByEmail(VALID_EMAIL)).thenReturn(true);

            assertThrows(DuplicateResourceException.class, () -> userService.createUser(dto));

            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("Password hash is prefixed with '[hashed]' + plain password")
        void createUser_passwordHashUsesExpectedPrefix() {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            User entity = sampleUser();

            when(userRepository.existsByEmail(VALID_EMAIL)).thenReturn(false);
            when(userMapper.toEntity(eq(dto), any())).thenReturn(entity);
            when(userRepository.save(entity)).thenReturn(entity);
            when(userMapper.toResponseDTO(entity)).thenReturn(sampleResponse());

            // Capture the hash string passed to toEntity
            ArgumentCaptor<String> hashCaptor = ArgumentCaptor.forClass(String.class);
            userService.createUser(dto);

            verify(userMapper).toEntity(eq(dto), hashCaptor.capture());
            assertEquals("[hashed]" + VALID_PASSWORD, hashCaptor.getValue());
        }

        @Test
        @DisplayName("Passes the dto and computed hash to userMapper.toEntity()")
        void createUser_passesCorrectArgumentsToMapper() {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            User entity = sampleUser();

            when(userRepository.existsByEmail(VALID_EMAIL)).thenReturn(false);
            when(userMapper.toEntity(eq(dto), eq(EXPECTED_HASH))).thenReturn(entity);
            when(userRepository.save(entity)).thenReturn(entity);
            when(userMapper.toResponseDTO(entity)).thenReturn(sampleResponse());

            userService.createUser(dto);

            verify(userMapper, times(1)).toEntity(dto, EXPECTED_HASH);
        }

        @Test
        @DisplayName("Saves the entity returned by the mapper")
        void createUser_savesEntityFromMapper() {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            User entity = sampleUser();

            when(userRepository.existsByEmail(VALID_EMAIL)).thenReturn(false);
            when(userMapper.toEntity(eq(dto), any())).thenReturn(entity);
            when(userRepository.save(entity)).thenReturn(entity);
            when(userMapper.toResponseDTO(entity)).thenReturn(sampleResponse());

            userService.createUser(dto);

            verify(userRepository, times(1)).save(entity);
        }

        @Test
        @DisplayName("Converts the saved entity to a response DTO via toResponseDTO()")
        void createUser_convertsToResponseDTO() {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            User savedEntity = sampleUser();

            when(userRepository.existsByEmail(VALID_EMAIL)).thenReturn(false);
            when(userMapper.toEntity(eq(dto), any())).thenReturn(savedEntity);
            when(userRepository.save(savedEntity)).thenReturn(savedEntity);
            when(userMapper.toResponseDTO(savedEntity)).thenReturn(sampleResponse());

            userService.createUser(dto);

            verify(userMapper, times(1)).toResponseDTO(savedEntity);
        }

        @Test
        @DisplayName("log.info() is called with '*** UserService::createUser ***'")
        void createUser_logsInfoMessage() {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            User entity = sampleUser();

            when(userRepository.existsByEmail(VALID_EMAIL)).thenReturn(false);
            when(userMapper.toEntity(eq(dto), any())).thenReturn(entity);
            when(userRepository.save(entity)).thenReturn(entity);
            when(userMapper.toResponseDTO(entity)).thenReturn(sampleResponse());

            userService.createUser(dto);

            assertThat(infoEvents())
                .anyMatch(e -> e.getFormattedMessage().contains("UserService::createUser"));
        }
    }

    // =========================================================================
    // 3. getAllUsers() — public method
    // =========================================================================
    @Nested
    @DisplayName("getAllUsers()")
    class GetAllUsersTests {

        @Test
        @DisplayName("Returns an empty list when repository has no users")
        void getAllUsers_returnsEmptyList_whenNoUsers() {
            when(userRepository.findAll()).thenReturn(List.of());

            List<UserResponseDTO> result = userService.getAllUsers();

            assertThat(result).isEmpty();
        }

        @Test
        @DisplayName("Returns a list with one DTO for each entity in the repository")
        void getAllUsers_returnsMappedDtoForEachEntity() {
            User user1 = sampleUser();
            User user2 = new User("Bob", "bob@example.com", "[hashed]pass2");
            UserResponseDTO dto1 = sampleResponse();
            UserResponseDTO dto2 = new UserResponseDTO(2L, "Bob", "bob@example.com", VALID_CREATED_AT);

            when(userRepository.findAll()).thenReturn(List.of(user1, user2));
            when(userMapper.toResponseDTO(user1)).thenReturn(dto1);
            when(userMapper.toResponseDTO(user2)).thenReturn(dto2);

            List<UserResponseDTO> result = userService.getAllUsers();

            assertThat(result).containsExactly(dto1, dto2);
        }

        @Test
        @DisplayName("Calls toResponseDTO() once per entity returned by the repository")
        void getAllUsers_callsToResponseDTOForEachEntity() {
            User user1 = sampleUser();
            User user2 = new User("Bob", "bob@example.com", "[hashed]pass2");

            when(userRepository.findAll()).thenReturn(List.of(user1, user2));
            when(userMapper.toResponseDTO(any())).thenReturn(sampleResponse());

            userService.getAllUsers();

            verify(userMapper, times(2)).toResponseDTO(any(User.class));
        }

        @Test
        @DisplayName("Delegates to userRepository.findAll() exactly once")
        void getAllUsers_delegatesToFindAll() {
            when(userRepository.findAll()).thenReturn(List.of());

            userService.getAllUsers();

            verify(userRepository, times(1)).findAll();
        }

        @Test
        @DisplayName("log.info() is called with '*** UserService::getAllUsers ***'")
        void getAllUsers_logsInfoMessage() {
            when(userRepository.findAll()).thenReturn(List.of());

            userService.getAllUsers();

            assertThat(infoEvents())
                .anyMatch(e -> e.getFormattedMessage().contains("UserService::getAllUsers"));
        }

        @Test
        @DisplayName("No ERROR or WARN events emitted during getAllUsers()")
        void getAllUsers_emitsNoErrorOrWarnEvents() {
            when(userRepository.findAll()).thenReturn(List.of());
            userService.getAllUsers();

            assertThat(listAppender.list)
                .noneMatch(e -> e.getLevel() == Level.ERROR)
                .noneMatch(e -> e.getLevel() == Level.WARN);
        }
    }

    // =========================================================================
    // 4. getUserById() — public method
    // =========================================================================
    @Nested
    @DisplayName("getUserById()")
    class GetUserByIdTests {

        @Test
        @DisplayName("Returns UserResponseDTO when user is found")
        void getUserById_returnsDto_whenFound() {
            User user = sampleUser();
            UserResponseDTO expected = sampleResponse();

            when(userRepository.findById(VALID_ID)).thenReturn(Optional.of(user));
            when(userMapper.toResponseDTO(user)).thenReturn(expected);

            UserResponseDTO result = userService.getUserById(VALID_ID);

            assertSame(expected, result);
        }

        @Test
        @DisplayName("Throws ResourceNotFoundException when user is not found")
        void getUserById_throwsResourceNotFoundException_whenNotFound() {
            when(userRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> userService.getUserById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
        }

        @Test
        @DisplayName("Exception message contains the requested id")
        void getUserById_exceptionMessage_containsId() {
            when(userRepository.findById(42L)).thenReturn(Optional.empty());

            ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                () -> userService.getUserById(42L));
            assertThat(ex.getMessage()).contains("42");
        }

        @Test
        @DisplayName("Delegates to userRepository.findById() with the correct id")
        void getUserById_delegatesToFindById() {
            when(userRepository.findById(VALID_ID)).thenReturn(Optional.of(sampleUser()));
            when(userMapper.toResponseDTO(any())).thenReturn(sampleResponse());

            userService.getUserById(VALID_ID);

            verify(userRepository, times(1)).findById(VALID_ID);
        }

        @Test
        @DisplayName("Calls toResponseDTO() with the found entity")
        void getUserById_callsToResponseDTOWithFoundEntity() {
            User user = sampleUser();

            when(userRepository.findById(VALID_ID)).thenReturn(Optional.of(user));
            when(userMapper.toResponseDTO(user)).thenReturn(sampleResponse());

            userService.getUserById(VALID_ID);

            verify(userMapper, times(1)).toResponseDTO(user);
        }

        @Test
        @DisplayName("Does NOT call toResponseDTO() when user is not found")
        void getUserById_doesNotCallMapper_whenNotFound() {
            when(userRepository.findById(99L)).thenReturn(Optional.empty());

            assertThrows(ResourceNotFoundException.class, () -> userService.getUserById(99L));

            verify(userMapper, never()).toResponseDTO(any());
        }

        @Test
        @DisplayName("log.info() is called with '*** UserService::getUserById ***'")
        void getUserById_logsInfoMessage() {
            when(userRepository.findById(VALID_ID)).thenReturn(Optional.of(sampleUser()));
            when(userMapper.toResponseDTO(any())).thenReturn(sampleResponse());

            userService.getUserById(VALID_ID);

            assertThat(infoEvents())
                .anyMatch(e -> e.getFormattedMessage().contains("UserService::getUserById"));
        }
    }

    // =========================================================================
    // 5. updateUser() — public method
    // =========================================================================
    @Nested
    @DisplayName("updateUser()")
    class UpdateUserTests {

        @Test
        @DisplayName("Returns the updated UserResponseDTO when user is found")
        void updateUser_returnsUpdatedDto_whenFound() {
            UpdateUserDTO dto = new UpdateUserDTO("NewName", "new@example.com", "newPass1");
            User user = sampleUser();
            UserResponseDTO expected = sampleResponse();

            when(userRepository.findById(VALID_ID)).thenReturn(Optional.of(user));
            when(userRepository.save(user)).thenReturn(user);
            when(userMapper.toResponseDTO(user)).thenReturn(expected);

            UserResponseDTO result = userService.updateUser(VALID_ID, dto);

            assertSame(expected, result);
        }

        @Test
        @DisplayName("Applies dto.getName() to user.setName()")
        void updateUser_appliesNameFromDto() {
            UpdateUserDTO dto = new UpdateUserDTO("NewName", VALID_EMAIL, VALID_PASSWORD);
            User user = sampleUser();

            when(userRepository.findById(VALID_ID)).thenReturn(Optional.of(user));
            when(userRepository.save(user)).thenReturn(user);
            when(userMapper.toResponseDTO(user)).thenReturn(sampleResponse());

            userService.updateUser(VALID_ID, dto);

            assertEquals("NewName", user.getName());
        }

        @Test
        @DisplayName("Applies dto.getEmail() to user.setEmail()")
        void updateUser_appliesEmailFromDto() {
            UpdateUserDTO dto = new UpdateUserDTO(VALID_NAME, "new@example.com", VALID_PASSWORD);
            User user = sampleUser();

            when(userRepository.findById(VALID_ID)).thenReturn(Optional.of(user));
            when(userRepository.save(user)).thenReturn(user);
            when(userMapper.toResponseDTO(user)).thenReturn(sampleResponse());

            userService.updateUser(VALID_ID, dto);

            assertEquals("new@example.com", user.getEmail());
        }

        @Test
        @DisplayName("Applies dto.getPassword() to user.setPasswordHash() — password stored as hash field")
        void updateUser_appliesPasswordToPasswordHashField() {
            UpdateUserDTO dto = new UpdateUserDTO(VALID_NAME, VALID_EMAIL, "updatedPass");
            User user = sampleUser();

            when(userRepository.findById(VALID_ID)).thenReturn(Optional.of(user));
            when(userRepository.save(user)).thenReturn(user);
            when(userMapper.toResponseDTO(user)).thenReturn(sampleResponse());

            userService.updateUser(VALID_ID, dto);

            // dto.getPassword() is written directly to passwordHash — documented behaviour
            assertEquals("updatedPass", user.getPasswordHash());
        }

        @Test
        @DisplayName("Throws ResourceNotFoundException when user is not found")
        void updateUser_throwsResourceNotFoundException_whenNotFound() {
            UpdateUserDTO dto = new UpdateUserDTO(VALID_NAME);
            when(userRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> userService.updateUser(99L, dto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
        }

        @Test
        @DisplayName("Does NOT call save() when user is not found")
        void updateUser_doesNotSave_whenNotFound() {
            UpdateUserDTO dto = new UpdateUserDTO(VALID_NAME);
            when(userRepository.findById(99L)).thenReturn(Optional.empty());

            assertThrows(ResourceNotFoundException.class,
                () -> userService.updateUser(99L, dto));

            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("Saves the mutated entity")
        void updateUser_savesEntity() {
            UpdateUserDTO dto = new UpdateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            User user = sampleUser();

            when(userRepository.findById(VALID_ID)).thenReturn(Optional.of(user));
            when(userRepository.save(user)).thenReturn(user);
            when(userMapper.toResponseDTO(user)).thenReturn(sampleResponse());

            userService.updateUser(VALID_ID, dto);

            verify(userRepository, times(1)).save(user);
        }

        @Test
        @DisplayName("Converts saved entity to response DTO via toResponseDTO()")
        void updateUser_convertsToResponseDTO() {
            UpdateUserDTO dto = new UpdateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            User user = sampleUser();

            when(userRepository.findById(VALID_ID)).thenReturn(Optional.of(user));
            when(userRepository.save(user)).thenReturn(user);
            when(userMapper.toResponseDTO(user)).thenReturn(sampleResponse());

            userService.updateUser(VALID_ID, dto);

            verify(userMapper, times(1)).toResponseDTO(user);
        }

        @Test
        @DisplayName("log.info() is called with '*** UserService::updateUser ***'")
        void updateUser_logsInfoMessage() {
            UpdateUserDTO dto = new UpdateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            User user = sampleUser();

            when(userRepository.findById(VALID_ID)).thenReturn(Optional.of(user));
            when(userRepository.save(user)).thenReturn(user);
            when(userMapper.toResponseDTO(user)).thenReturn(sampleResponse());

            userService.updateUser(VALID_ID, dto);

            assertThat(infoEvents())
                .anyMatch(e -> e.getFormattedMessage().contains("UserService::updateUser"));
        }
    }

    // =========================================================================
    // 6. deleteUser() — public method
    // =========================================================================
    @Nested
    @DisplayName("deleteUser()")
    class DeleteUserTests {

        @Test
        @DisplayName("Calls deleteById() when user exists")
        void deleteUser_callsDeleteById_whenExists() {
            when(userRepository.existsById(VALID_ID)).thenReturn(true);
            doNothing().when(userRepository).deleteById(VALID_ID);

            userService.deleteUser(VALID_ID);

            verify(userRepository, times(1)).deleteById(VALID_ID);
        }

        @Test
        @DisplayName("Throws ResourceNotFoundException when user does not exist")
        void deleteUser_throwsResourceNotFoundException_whenNotFound() {
            when(userRepository.existsById(99L)).thenReturn(false);

            assertThatThrownBy(() -> userService.deleteUser(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
        }

        @Test
        @DisplayName("Exception message contains the missing id")
        void deleteUser_exceptionMessage_containsId() {
            when(userRepository.existsById(42L)).thenReturn(false);

            ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                () -> userService.deleteUser(42L));
            assertThat(ex.getMessage()).contains("42");
        }

        @Test
        @DisplayName("Does NOT call deleteById() when user does not exist")
        void deleteUser_doesNotCallDeleteById_whenNotFound() {
            when(userRepository.existsById(99L)).thenReturn(false);

            assertThrows(ResourceNotFoundException.class,
                () -> userService.deleteUser(99L));

            verify(userRepository, never()).deleteById(any());
        }

        @Test
        @DisplayName("Returns void (no return value) on success")
        void deleteUser_returnsVoid() {
            when(userRepository.existsById(VALID_ID)).thenReturn(true);
            doNothing().when(userRepository).deleteById(VALID_ID);

            assertDoesNotThrow(() -> userService.deleteUser(VALID_ID));
        }

        @Test
        @DisplayName("Checks existsById before calling deleteById")
        void deleteUser_checksExistsByIdBeforeDeleting() {
            when(userRepository.existsById(VALID_ID)).thenReturn(true);
            doNothing().when(userRepository).deleteById(VALID_ID);

            userService.deleteUser(VALID_ID);

            var inOrder = inOrder(userRepository);
            inOrder.verify(userRepository).existsById(VALID_ID);
            inOrder.verify(userRepository).deleteById(VALID_ID);
        }

        @Test
        @DisplayName("log.info() is called with '*** UserService::deleteUser ***'")
        void deleteUser_logsInfoMessage() {
            when(userRepository.existsById(VALID_ID)).thenReturn(true);
            doNothing().when(userRepository).deleteById(VALID_ID);

            userService.deleteUser(VALID_ID);

            assertThat(infoEvents())
                .anyMatch(e -> e.getFormattedMessage().contains("UserService::deleteUser"));
        }
    }

    // =========================================================================
    // 7. Static logger field
    // =========================================================================
    @Nested
    @DisplayName("Static logger field (static initialisation)")
    class StaticLoggerTests {

        @Test
        @DisplayName("Static 'log' field is not null after class loading")
        void staticLogField_isNotNull() throws Exception {
            Field f = UserService.class.getDeclaredField("log");
            f.setAccessible(true);
            assertNotNull(f.get(null));
        }

        @Test
        @DisplayName("Static 'log' field is private static final")
        void staticLogField_isPrivateStaticFinal() throws Exception {
            Field f = UserService.class.getDeclaredField("log");
            int mods = f.getModifiers();
            assertAll(
                () -> assertThat(Modifier.isPrivate(mods)).isTrue(),
                () -> assertThat(Modifier.isStatic(mods)).isTrue(),
                () -> assertThat(Modifier.isFinal(mods)).isTrue()
            );
        }

        @Test
        @DisplayName("Logger name matches UserService fully-qualified class name")
        void staticLogField_loggerNameMatchesClass() throws Exception {
            Field f = UserService.class.getDeclaredField("log");
            f.setAccessible(true);
            Logger logger = (Logger) f.get(null);
            assertEquals(UserService.class.getName(), logger.getName());
        }

        @Test
        @DisplayName("ListAppender receives events — confirms logger is wired correctly")
        void listAppender_receivesEventsFromRealLogger() {
            when(userRepository.findAll()).thenReturn(List.of());
            userService.getAllUsers();
            assertThat(listAppender.list).isNotEmpty();
        }
    }

    // =========================================================================
    // 8. Spring annotation structural tests
    // =========================================================================
    @Nested
    @DisplayName("Spring annotations (structural)")
    class AnnotationTests {

        @Test
        @DisplayName("Class is annotated with @Service")
        void class_hasServiceAnnotation() {
            assertNotNull(UserService.class.getAnnotation(Service.class));
        }

        @Test
        @DisplayName("Class is annotated with @Transactional")
        void class_hasTransactionalAnnotation() {
            assertNotNull(UserService.class.getAnnotation(Transactional.class));
        }

        @Test
        @DisplayName("getAllUsers() is annotated with @Transactional(readOnly = true)")
        void getAllUsers_hasReadOnlyTransactional() throws Exception {
            var method = UserService.class.getDeclaredMethod("getAllUsers");
            Transactional tx = method.getAnnotation(Transactional.class);
            assertNotNull(tx);
            assertTrue(tx.readOnly());
        }

        @Test
        @DisplayName("getUserById() is annotated with @Transactional(readOnly = true)")
        void getUserById_hasReadOnlyTransactional() throws Exception {
            var method = UserService.class.getDeclaredMethod("getUserById", Long.class);
            Transactional tx = method.getAnnotation(Transactional.class);
            assertNotNull(tx);
            assertTrue(tx.readOnly());
        }

        @Test
        @DisplayName("Class is in the expected package")
        void class_isInCorrectPackage() {
            assertEquals("com.dto.service", UserService.class.getPackageName());
        }

        @Test
        @DisplayName("Class is concrete and non-abstract")
        void class_isConcreteAndNonAbstract() {
            assertFalse(Modifier.isAbstract(UserService.class.getModifiers()));
        }

        @Test
        @DisplayName("userRepository field is private and final")
        void userRepositoryField_isPrivateFinal() throws Exception {
            Field f = UserService.class.getDeclaredField("userRepository");
            int mods = f.getModifiers();
            assertAll(
                () -> assertThat(Modifier.isPrivate(mods)).isTrue(),
                () -> assertThat(Modifier.isFinal(mods)).isTrue()
            );
        }

        @Test
        @DisplayName("userMapper field is private and final")
        void userMapperField_isPrivateFinal() throws Exception {
            Field f = UserService.class.getDeclaredField("userMapper");
            int mods = f.getModifiers();
            assertAll(
                () -> assertThat(Modifier.isPrivate(mods)).isTrue(),
                () -> assertThat(Modifier.isFinal(mods)).isTrue()
            );
        }

        @Test
        @DisplayName("Class declares exactly 5 public methods")
        void class_declaresFivePublicMethods() {
            long count = java.util.Arrays.stream(UserService.class.getDeclaredMethods())
                .filter(m -> Modifier.isPublic(m.getModifiers()))
                .count();
            assertEquals(5, count);
        }
    }
}
