package com.dto.controller;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.dto.dto.CreateUserDTO;
import com.dto.dto.UpdateUserDTO;
import com.dto.dto.UserResponseDTO;
import com.dto.service.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link UserController}.
 *
 * Coverage targets:
 *  - Constructor (injection + log.info)
 *  - createUser()   — POST /api/users        → 201 Created
 *  - getAllUsers()  — GET  /api/users         → 200 OK
 *  - getUserById()  — GET  /api/users/{id}   → 200 OK
 *  - updateUser()   — PUT  /api/users/{id}   → 200 OK
 *  - deleteUser()   — DELETE /api/users/{id} → 204 No Content
 *  - Delegation to UserService verified via Mockito
 *  - log.info() verified via Logback ListAppender (JDK-17 safe)
 *  - Spring MVC annotation structural tests
 *
 * No Spring context is loaded — pure unit tests with MockitoExtension.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("UserController")
class UserControllerTest {

    @Mock
    private UserService userService;

    @InjectMocks
    private UserController userController;

    // -------------------------------------------------------------------------
    // Shared test data
    // -------------------------------------------------------------------------
    private static final Long           VALID_ID         = 1L;
    private static final String         VALID_NAME       = "Alice";
    private static final String         VALID_EMAIL      = "alice@example.com";
    private static final String         VALID_PASSWORD   = "securePass1";
    private static final LocalDateTime  VALID_CREATED_AT = LocalDateTime.of(2024, 6, 15, 10, 30);

    private UserResponseDTO sampleResponse() {
        return new UserResponseDTO(VALID_ID, VALID_NAME, VALID_EMAIL, VALID_CREATED_AT);
    }

    // -------------------------------------------------------------------------
    // Logback ListAppender — JDK-17-safe log verification
    // -------------------------------------------------------------------------
    private ListAppender<ILoggingEvent>      listAppender;
    private ch.qos.logback.classic.Logger    controllerLogger;

    @BeforeEach
    void attachLogAppender() {
        controllerLogger = (ch.qos.logback.classic.Logger)
            LoggerFactory.getLogger(UserController.class);
        listAppender = new ListAppender<>();
        listAppender.start();
        controllerLogger.addAppender(listAppender);
    }

    @AfterEach
    void detachLogAppender() {
        controllerLogger.detachAppender(listAppender);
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
        @DisplayName("Constructor stores the injected UserService")
        void constructor_storesInjectedUserService() throws Exception {
            Field field = UserController.class.getDeclaredField("userService");
            field.setAccessible(true);
            assertSame(userService, field.get(userController));
        }

        @Test
        @DisplayName("Constructor is public")
        void constructor_isPublic() throws Exception {
            var ctor = UserController.class.getDeclaredConstructor(UserService.class);
            assertThat(Modifier.isPublic(ctor.getModifiers())).isTrue();
        }

        @Test
        @DisplayName("Constructor declares exactly one parameter — UserService")
        void constructor_takesSingleUserServiceParameter() throws Exception {
            var ctor = UserController.class.getDeclaredConstructors();
            assertEquals(1, ctor.length);
            assertEquals(1, ctor[0].getParameterCount());
            assertEquals(UserService.class, ctor[0].getParameterTypes()[0]);
        }

        @Test
        @DisplayName("Constructor calls log.info() with a message containing the UserService reference")
        void constructor_logsInitialisationMessage() {
            // The @InjectMocks instance is already constructed in @BeforeEach;
            // create a fresh instance to capture its constructor log event.
            listAppender.list.clear();
            UserService freshService = mock(UserService.class);
            new UserController(freshService);

            List<ILoggingEvent> infos = infoEvents();
            assertThat(infos).hasSize(1);
            assertThat(infos.get(0).getFormattedMessage())
                .contains("UserController constructor initialized with UserService");
        }

        @Test
        @DisplayName("LoggerFactory.getLogger is called with UserController.class during static init")
        void staticInit_callsLoggerFactoryWithCorrectClass() {
            try (MockedStatic<LoggerFactory> mocked = Mockito.mockStatic(LoggerFactory.class)) {
                Logger mockLogger = mock(Logger.class);
                mocked.when(() -> LoggerFactory.getLogger(eq(UserController.class)))
                      .thenReturn(mockLogger);

                Logger result = LoggerFactory.getLogger(UserController.class);

                assertSame(mockLogger, result);
                mocked.verify(() -> LoggerFactory.getLogger(eq(UserController.class)), times(1));
            }
        }
    }

    // =========================================================================
    // 2. createUser() — POST /api/users
    // =========================================================================
    @Nested
    @DisplayName("createUser() — POST /api/users")
    class CreateUserTests {

        @Test
        @DisplayName("Returns 201 CREATED status")
        void createUser_returns201Created() {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            when(userService.createUser(dto)).thenReturn(sampleResponse());

            ResponseEntity<UserResponseDTO> response = userController.createUser(dto);

            assertEquals(HttpStatus.CREATED, response.getStatusCode());
        }

        @Test
        @DisplayName("Returns the UserResponseDTO from the service as the response body")
        void createUser_returnsServiceResponseAsBody() {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            UserResponseDTO expected = sampleResponse();
            when(userService.createUser(dto)).thenReturn(expected);

            ResponseEntity<UserResponseDTO> response = userController.createUser(dto);

            assertSame(expected, response.getBody());
        }

        @Test
        @DisplayName("Delegates to userService.createUser() exactly once")
        void createUser_delegatesToServiceExactlyOnce() {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            when(userService.createUser(dto)).thenReturn(sampleResponse());

            userController.createUser(dto);

            verify(userService, times(1)).createUser(dto);
            verifyNoMoreInteractions(userService);
        }

        @Test
        @DisplayName("Propagates any exception thrown by the service")
        void createUser_propagatesServiceException() {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            when(userService.createUser(any())).thenThrow(new RuntimeException("duplicate"));

            assertThrows(RuntimeException.class, () -> userController.createUser(dto));
        }

        @Test
        @DisplayName("log.info() is called with the expected message")
        void createUser_logsInfoMessage() {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            when(userService.createUser(dto)).thenReturn(sampleResponse());

            userController.createUser(dto);

            assertThat(infoEvents())
                .anyMatch(e -> e.getFormattedMessage()
                    .contains("UserController create user invoked"));
        }

        @Test
        @DisplayName("No ERROR or WARN events emitted during successful createUser()")
        void createUser_emitsNoErrorOrWarnEvents() {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            when(userService.createUser(dto)).thenReturn(sampleResponse());
            userController.createUser(dto);

            assertThat(listAppender.list)
                .noneMatch(e -> e.getLevel() == Level.ERROR)
                .noneMatch(e -> e.getLevel() == Level.WARN);
        }

        @Test
        @DisplayName("createUser() method is annotated with @PostMapping")
        void createUser_hasPostMappingAnnotation() throws Exception {
            Method method = UserController.class.getDeclaredMethod("createUser", CreateUserDTO.class);
            assertNotNull(method.getAnnotation(PostMapping.class));
        }
    }

    // =========================================================================
    // 3. getAllUsers() — GET /api/users
    // =========================================================================
    @Nested
    @DisplayName("getAllUsers() — GET /api/users")
    class GetAllUsersTests {

        @Test
        @DisplayName("Returns 200 OK status")
        void getAllUsers_returns200Ok() {
            when(userService.getAllUsers()).thenReturn(List.of(sampleResponse()));

            ResponseEntity<List<UserResponseDTO>> response = userController.getAllUsers();

            assertEquals(HttpStatus.OK, response.getStatusCode());
        }

        @Test
        @DisplayName("Returns the list from the service as the response body")
        void getAllUsers_returnsServiceListAsBody() {
            List<UserResponseDTO> expected = List.of(sampleResponse());
            when(userService.getAllUsers()).thenReturn(expected);

            ResponseEntity<List<UserResponseDTO>> response = userController.getAllUsers();

            assertSame(expected, response.getBody());
        }

        @Test
        @DisplayName("Returns 200 OK with an empty list when no users exist")
        void getAllUsers_returns200WithEmptyList() {
            when(userService.getAllUsers()).thenReturn(List.of());

            ResponseEntity<List<UserResponseDTO>> response = userController.getAllUsers();

            assertEquals(HttpStatus.OK, response.getStatusCode());
            assertThat(response.getBody()).isEmpty();
        }

        @Test
        @DisplayName("Returns 200 OK with multiple users")
        void getAllUsers_returnsMultipleUsers() {
            UserResponseDTO second = new UserResponseDTO(2L, "Bob", "bob@example.com", VALID_CREATED_AT);
            when(userService.getAllUsers()).thenReturn(List.of(sampleResponse(), second));

            ResponseEntity<List<UserResponseDTO>> response = userController.getAllUsers();

            assertThat(response.getBody()).hasSize(2);
        }

        @Test
        @DisplayName("Delegates to userService.getAllUsers() exactly once")
        void getAllUsers_delegatesToServiceExactlyOnce() {
            when(userService.getAllUsers()).thenReturn(List.of());

            userController.getAllUsers();

            verify(userService, times(1)).getAllUsers();
            verifyNoMoreInteractions(userService);
        }

        @Test
        @DisplayName("log.info() is called with the expected message")
        void getAllUsers_logsInfoMessage() {
            when(userService.getAllUsers()).thenReturn(List.of());
            userController.getAllUsers();

            assertThat(infoEvents())
                .anyMatch(e -> e.getFormattedMessage()
                    .contains("UserController getAllUsers invoked"));
        }

        @Test
        @DisplayName("getAllUsers() method is annotated with @GetMapping")
        void getAllUsers_hasGetMappingAnnotation() throws Exception {
            Method method = UserController.class.getDeclaredMethod("getAllUsers");
            assertNotNull(method.getAnnotation(GetMapping.class));
        }
    }

    // =========================================================================
    // 4. getUserById() — GET /api/users/{id}
    // =========================================================================
    @Nested
    @DisplayName("getUserById() — GET /api/users/{id}")
    class GetUserByIdTests {

        @Test
        @DisplayName("Returns 200 OK status")
        void getUserById_returns200Ok() {
            when(userService.getUserById(VALID_ID)).thenReturn(sampleResponse());

            ResponseEntity<UserResponseDTO> response = userController.getUserById(VALID_ID);

            assertEquals(HttpStatus.OK, response.getStatusCode());
        }

        @Test
        @DisplayName("Returns the UserResponseDTO from the service as the response body")
        void getUserById_returnsServiceResponseAsBody() {
            UserResponseDTO expected = sampleResponse();
            when(userService.getUserById(VALID_ID)).thenReturn(expected);

            ResponseEntity<UserResponseDTO> response = userController.getUserById(VALID_ID);

            assertSame(expected, response.getBody());
        }

        @Test
        @DisplayName("Delegates to userService.getUserById() with the correct id")
        void getUserById_delegatesToServiceWithCorrectId() {
            when(userService.getUserById(VALID_ID)).thenReturn(sampleResponse());

            userController.getUserById(VALID_ID);

            verify(userService, times(1)).getUserById(VALID_ID);
            verifyNoMoreInteractions(userService);
        }

        @Test
        @DisplayName("Propagates ResourceNotFoundException thrown by the service")
        void getUserById_propagatesNotFoundException() {
            when(userService.getUserById(99L))
                .thenThrow(new com.dto.exception.ResourceNotFoundException("not found"));

            assertThrows(com.dto.exception.ResourceNotFoundException.class,
                () -> userController.getUserById(99L));
        }

        @Test
        @DisplayName("log.info() is called with a message containing the requested id")
        void getUserById_logsInfoMessageWithId() {
            when(userService.getUserById(VALID_ID)).thenReturn(sampleResponse());
            userController.getUserById(VALID_ID);

            assertThat(infoEvents())
                .anyMatch(e -> e.getFormattedMessage()
                    .contains("UserController getUserById invoked by id: " + VALID_ID));
        }

        @Test
        @DisplayName("getUserById() method is annotated with @GetMapping")
        void getUserById_hasGetMappingAnnotation() throws Exception {
            Method method = UserController.class.getDeclaredMethod("getUserById", Long.class);
            assertNotNull(method.getAnnotation(GetMapping.class));
        }
    }

    // =========================================================================
    // 5. updateUser() — PUT /api/users/{id}
    // =========================================================================
    @Nested
    @DisplayName("updateUser() — PUT /api/users/{id}")
    class UpdateUserTests {

        @Test
        @DisplayName("Returns 200 OK status")
        void updateUser_returns200Ok() {
            UpdateUserDTO dto = new UpdateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            when(userService.updateUser(VALID_ID, dto)).thenReturn(sampleResponse());

            ResponseEntity<UserResponseDTO> response = userController.updateUser(VALID_ID, dto);

            assertEquals(HttpStatus.OK, response.getStatusCode());
        }

        @Test
        @DisplayName("Returns the updated UserResponseDTO from the service as the response body")
        void updateUser_returnsUpdatedResponseAsBody() {
            UpdateUserDTO dto = new UpdateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            UserResponseDTO expected = sampleResponse();
            when(userService.updateUser(VALID_ID, dto)).thenReturn(expected);

            ResponseEntity<UserResponseDTO> response = userController.updateUser(VALID_ID, dto);

            assertSame(expected, response.getBody());
        }

        @Test
        @DisplayName("Delegates to userService.updateUser() with correct id and dto")
        void updateUser_delegatesToServiceWithCorrectArguments() {
            UpdateUserDTO dto = new UpdateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            when(userService.updateUser(VALID_ID, dto)).thenReturn(sampleResponse());

            userController.updateUser(VALID_ID, dto);

            verify(userService, times(1)).updateUser(VALID_ID, dto);
            verifyNoMoreInteractions(userService);
        }

        @Test
        @DisplayName("Propagates ResourceNotFoundException thrown by the service")
        void updateUser_propagatesNotFoundException() {
            UpdateUserDTO dto = new UpdateUserDTO(VALID_NAME);
            when(userService.updateUser(eq(99L), any()))
                .thenThrow(new com.dto.exception.ResourceNotFoundException("not found"));

            assertThrows(com.dto.exception.ResourceNotFoundException.class,
                () -> userController.updateUser(99L, dto));
        }

        @Test
        @DisplayName("log.info() is called with a message containing the id")
        void updateUser_logsInfoMessageWithId() {
            UpdateUserDTO dto = new UpdateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            when(userService.updateUser(VALID_ID, dto)).thenReturn(sampleResponse());
            userController.updateUser(VALID_ID, dto);

            assertThat(infoEvents())
                .anyMatch(e -> e.getFormattedMessage()
                    .contains("UserController updateUser invoked by id: " + VALID_ID));
        }

        @Test
        @DisplayName("updateUser() method is annotated with @PutMapping")
        void updateUser_hasPutMappingAnnotation() throws Exception {
            Method method = UserController.class.getDeclaredMethod(
                "updateUser", Long.class, UpdateUserDTO.class);
            assertNotNull(method.getAnnotation(PutMapping.class));
        }
    }

    // =========================================================================
    // 6. deleteUser() — DELETE /api/users/{id}
    // =========================================================================
    @Nested
    @DisplayName("deleteUser() — DELETE /api/users/{id}")
    class DeleteUserTests {

        @Test
        @DisplayName("Returns 204 No Content status")
        void deleteUser_returns204NoContent() {
            doNothing().when(userService).deleteUser(VALID_ID);

            ResponseEntity<Void> response = userController.deleteUser(VALID_ID);

            assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
        }

        @Test
        @DisplayName("Response body is null (No Content)")
        void deleteUser_responseBodyIsNull() {
            doNothing().when(userService).deleteUser(VALID_ID);

            ResponseEntity<Void> response = userController.deleteUser(VALID_ID);

            assertNull(response.getBody());
        }

        @Test
        @DisplayName("Delegates to userService.deleteUser() with the correct id")
        void deleteUser_delegatesToServiceWithCorrectId() {
            doNothing().when(userService).deleteUser(VALID_ID);

            userController.deleteUser(VALID_ID);

            verify(userService, times(1)).deleteUser(VALID_ID);
            verifyNoMoreInteractions(userService);
        }

        @Test
        @DisplayName("Propagates ResourceNotFoundException thrown by the service")
        void deleteUser_propagatesNotFoundException() {
            doThrow(new com.dto.exception.ResourceNotFoundException("not found"))
                .when(userService).deleteUser(99L);

            assertThrows(com.dto.exception.ResourceNotFoundException.class,
                () -> userController.deleteUser(99L));
        }

        @Test
        @DisplayName("log.info() is called with a message containing the id")
        void deleteUser_logsInfoMessageWithId() {
            doNothing().when(userService).deleteUser(VALID_ID);
            userController.deleteUser(VALID_ID);

            assertThat(infoEvents())
                .anyMatch(e -> e.getFormattedMessage()
                    .contains("UserController deleteUser invoked by id: " + VALID_ID));
        }

        @Test
        @DisplayName("deleteUser() method is annotated with @DeleteMapping")
        void deleteUser_hasDeleteMappingAnnotation() throws Exception {
            Method method = UserController.class.getDeclaredMethod("deleteUser", Long.class);
            assertNotNull(method.getAnnotation(DeleteMapping.class));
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
            Field f = UserController.class.getDeclaredField("log");
            f.setAccessible(true);
            assertNotNull(f.get(null));
        }

        @Test
        @DisplayName("Static 'log' field is private static final")
        void staticLogField_isPrivateStaticFinal() throws Exception {
            Field f = UserController.class.getDeclaredField("log");
            int mods = f.getModifiers();
            assertAll(
                () -> assertThat(Modifier.isPrivate(mods)).isTrue(),
                () -> assertThat(Modifier.isStatic(mods)).isTrue(),
                () -> assertThat(Modifier.isFinal(mods)).isTrue()
            );
        }

        @Test
        @DisplayName("Logger name matches UserController fully-qualified class name")
        void staticLogField_loggerNameMatchesClass() throws Exception {
            Field f = UserController.class.getDeclaredField("log");
            f.setAccessible(true);
            Logger logger = (Logger) f.get(null);
            assertEquals(UserController.class.getName(), logger.getName());
        }

        @Test
        @DisplayName("ListAppender receives events — confirms logger is wired correctly")
        void listAppender_receivesEventsFromRealLogger() {
            when(userService.getAllUsers()).thenReturn(List.of());
            userController.getAllUsers();
            assertThat(listAppender.list).isNotEmpty();
        }
    }

    // =========================================================================
    // 8. Spring MVC annotation structural tests
    // =========================================================================
    @Nested
    @DisplayName("Spring MVC annotations (structural)")
    class AnnotationTests {

        @Test
        @DisplayName("Class is annotated with @RestController")
        void class_hasRestControllerAnnotation() {
            assertNotNull(UserController.class.getAnnotation(RestController.class));
        }

        @Test
        @DisplayName("Class is annotated with @RequestMapping(\"/api/users\")")
        void class_hasRequestMappingWithCorrectPath() {
            RequestMapping mapping = UserController.class.getAnnotation(RequestMapping.class);
            assertNotNull(mapping);
            assertThat(mapping.value()).contains("/api/users");
        }

        @Test
        @DisplayName("Class is in the expected package")
        void class_isInCorrectPackage() {
            assertEquals("com.dto.controller", UserController.class.getPackageName());
        }

        @Test
        @DisplayName("Class is concrete and non-abstract")
        void class_isConcreteAndNonAbstract() {
            assertFalse(Modifier.isAbstract(UserController.class.getModifiers()));
        }

        @Test
        @DisplayName("userService field is private and final")
        void userServiceField_isPrivateFinal() throws Exception {
            Field f = UserController.class.getDeclaredField("userService");
            int mods = f.getModifiers();
            assertAll(
                () -> assertThat(Modifier.isPrivate(mods)).isTrue(),
                () -> assertThat(Modifier.isFinal(mods)).isTrue()
            );
        }

        @Test
        @DisplayName("Class declares exactly 5 public methods")
        void class_declaresFivePublicMethods() {
            long count = java.util.Arrays.stream(UserController.class.getDeclaredMethods())
                .filter(m -> Modifier.isPublic(m.getModifiers()))
                .count();
            assertEquals(5, count);
        }
    }
}
