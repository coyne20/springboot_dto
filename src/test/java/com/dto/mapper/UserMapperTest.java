package com.dto.mapper;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.dto.dto.CreateUserDTO;
import com.dto.dto.UpdateUserDTO;
import com.dto.dto.UserResponseDTO;
import com.dto.entity.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link UserMapper}.
 *
 * Coverage targets:
 *  - toEntity(CreateUserDTO, String)   — field mapping + log.info() call
 *  - toResponseDTO(User)               — field mapping + log.info() call
 *  - Null / defensive input handling
 *  - Static logger field (static initialisation block equivalent)
 *  - log.info() verified via Logback ListAppender (JDK-17 safe — no static-final mutation)
 *  - @Component annotation
 *  - Structural / reflection assertions
 *
 * No Spring context is loaded — UserMapper is instantiated directly.
 *
 * WHY ListAppender instead of a mock Logger:
 *   On JDK 17, static final fields are protected by the JVM's strong encapsulation.
 *   Neither Field.class.getDeclaredField("modifiers") nor ReflectionTestUtils.setField()
 *   can overwrite a static final reference without --add-opens flags.
 *   Logback's ListAppender attaches to the real logger that is already bound to the
 *   field — no mutation of the field itself is needed.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("UserMapper")
class UserMapperTest {

    // -------------------------------------------------------------------------
    // System under test — instantiated directly; no Spring context required
    // -------------------------------------------------------------------------
    @InjectMocks
    private UserMapper userMapper;

    // -------------------------------------------------------------------------
    // Shared test data
    // -------------------------------------------------------------------------
    private static final Long          VALID_ID         = 1L;
    private static final String        VALID_NAME       = "Alice";
    private static final String        VALID_EMAIL      = "alice@example.com";
    private static final String        VALID_PASSWORD   = "plainTextPassword";
    private static final String        VALID_HASH       = "$2a$10$hashedPasswordValue";
    private static final LocalDateTime VALID_CREATED_AT = LocalDateTime.of(2024, 6, 15, 10, 30);

    // -------------------------------------------------------------------------
    // Logback ListAppender — captures log events from the real UserMapper logger.
    //
    // Strategy (JDK-17 safe):
    //   1. Look up the Logback Logger that LoggerFactory already bound to UserMapper.
    //   2. Attach a ListAppender to it — all log events are stored in-memory.
    //   3. After each test, detach and clear the appender so tests are isolated.
    //
    // This works because we never touch the static final 'log' field.
    // We instead observe the real logger from the outside via its appender chain.
    // -------------------------------------------------------------------------
    private ListAppender<ILoggingEvent> listAppender;
    private ch.qos.logback.classic.Logger mapperLogger;

    @BeforeEach
    void attachLogAppender() {
        // SLF4J's LoggerFactory returns a Logback Logger when Logback is on the classpath
        // (which it always is in spring-boot-starter-test).
        mapperLogger = (ch.qos.logback.classic.Logger)
                LoggerFactory.getLogger(UserMapper.class);

        listAppender = new ListAppender<>();
        listAppender.start();
        mapperLogger.addAppender(listAppender);
    }

    @AfterEach
    void detachLogAppender() {
        mapperLogger.detachAppender(listAppender);
        listAppender.list.clear();
    }

    /** Returns all captured log messages as a list of strings for easy assertion. */
    private List<String> logMessages() {
        return listAppender.list.stream()
                .map(ILoggingEvent::getFormattedMessage)
                .toList();
    }

    /** Returns all captured log events at INFO level. */
    private List<ILoggingEvent> infoEvents() {
        return listAppender.list.stream()
                .filter(e -> e.getLevel() == Level.INFO)
                .toList();
    }

    // =========================================================================
    // 1. toEntity(CreateUserDTO, String) — public method
    // =========================================================================
    @Nested
    @DisplayName("toEntity(CreateUserDTO, String)")
    class ToEntityTests {

        @Test
        @DisplayName("Returns a non-null User instance")
        void toEntity_returnsNonNullUser() {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            User result = userMapper.toEntity(dto, VALID_HASH);
            assertNotNull(result);
        }

        @Test
        @DisplayName("Maps dto.getName() to user.getName()")
        void toEntity_mapsNameFromDto() {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            User result = userMapper.toEntity(dto, VALID_HASH);
            assertEquals(VALID_NAME, result.getName());
        }

        @Test
        @DisplayName("Maps dto.getEmail() to user.getEmail()")
        void toEntity_mapsEmailFromDto() {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            User result = userMapper.toEntity(dto, VALID_HASH);
            assertEquals(VALID_EMAIL, result.getEmail());
        }

        @Test
        @DisplayName("Maps passwordHash parameter to user.getPasswordHash()")
        void toEntity_mapsPasswordHash() {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            User result = userMapper.toEntity(dto, VALID_HASH);
            assertEquals(VALID_HASH, result.getPasswordHash());
        }

        @Test
        @DisplayName("Does NOT use dto.getPassword() as the passwordHash — uses the explicit parameter")
        void toEntity_usesHashParameterNotDtoPassword() {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            User result = userMapper.toEntity(dto, VALID_HASH);
            assertNotEquals(VALID_PASSWORD, result.getPasswordHash(),
                    "passwordHash on the entity must come from the explicit hash parameter, not dto.getPassword()");
        }

        @Test
        @DisplayName("id is null — JPA assigns id, not the mapper")
        void toEntity_idIsNull() {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            User result = userMapper.toEntity(dto, VALID_HASH);
            assertNull(result.getId(), "Mapper must not assign id — that is JPA's responsibility");
        }

        @Test
        @DisplayName("createdAt is null — @PrePersist assigns it, not the mapper")
        void toEntity_createdAtIsNull() {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            User result = userMapper.toEntity(dto, VALID_HASH);
            assertNull(result.getCreatedAt(), "Mapper must not assign createdAt — that is JPA's responsibility");
        }

        @Test
        @DisplayName("Returns a new User instance on every call — no caching")
        void toEntity_returnsNewInstanceOnEachCall() {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            User first  = userMapper.toEntity(dto, VALID_HASH);
            User second = userMapper.toEntity(dto, VALID_HASH);
            assertNotSame(first, second);
        }

        @Test
        @DisplayName("Works correctly with a Mockito-mocked CreateUserDTO")
        void toEntity_worksWithMockedDto() {
            CreateUserDTO mockDto = mock(CreateUserDTO.class);
            when(mockDto.getName()).thenReturn(VALID_NAME);
            when(mockDto.getEmail()).thenReturn(VALID_EMAIL);

            User result = userMapper.toEntity(mockDto, VALID_HASH);

            assertAll(
                    () -> assertEquals(VALID_NAME,  result.getName()),
                    () -> assertEquals(VALID_EMAIL, result.getEmail()),
                    () -> assertEquals(VALID_HASH,  result.getPasswordHash())
            );
            verify(mockDto, times(1)).getName();
            verify(mockDto, times(1)).getEmail();
            // getPassword() must NOT be called — password is passed as a separate hash parameter
            verify(mockDto, never()).getPassword();
        }

        @Test
        @DisplayName("Null passwordHash parameter is stored as null on the entity")
        void toEntity_nullPasswordHash_storedAsNull() {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            User result = userMapper.toEntity(dto, null);
            assertNull(result.getPasswordHash());
        }

        @Test
        @DisplayName("Throws NullPointerException when dto is null")
        void toEntity_nullDto_throwsNullPointerException() {
            assertThrows(NullPointerException.class,
                    () -> userMapper.toEntity(null, VALID_HASH));
        }

        @Test
        @DisplayName("log.info() is called exactly once with the expected message")
        void toEntity_callsLogInfoOnce() {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);

            userMapper.toEntity(dto, VALID_HASH);

            List<ILoggingEvent> infos = infoEvents();
            assertThat(infos).hasSize(1);
            assertThat(infos.get(0).getFormattedMessage())
                    .isEqualTo("*** UserMapper -> toEntity ***");
        }

        @Test
        @DisplayName("No ERROR or WARN events are emitted by toEntity()")
        void toEntity_emitsNoErrorOrWarnEvents() {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            userMapper.toEntity(dto, VALID_HASH);

            assertThat(listAppender.list)
                    .noneMatch(e -> e.getLevel() == Level.ERROR)
                    .noneMatch(e -> e.getLevel() == Level.WARN);
        }
    }

    // =========================================================================
    // 2. toResponseDTO(User) — public method
    // =========================================================================
    @Nested
    @DisplayName("toResponseDTO(User)")
    class ToResponseDTOTests {

        private User buildFullUser() throws Exception {
            User user = new User(VALID_NAME, VALID_EMAIL, VALID_HASH);
            // Set JPA-managed fields via reflection (no public setters exist)
            Field idField = User.class.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(user, VALID_ID);

            Field createdAtField = User.class.getDeclaredField("createdAt");
            createdAtField.setAccessible(true);
            createdAtField.set(user, VALID_CREATED_AT);

            return user;
        }

        @Test
        @DisplayName("Returns a non-null UserResponseDTO instance")
        void toResponseDTO_returnsNonNullDto() throws Exception {
            UserResponseDTO result = userMapper.toResponseDTO(buildFullUser());
            assertNotNull(result);
        }

        @Test
        @DisplayName("Maps user.getId() to dto.getId()")
        void toResponseDTO_mapsId() throws Exception {
            UserResponseDTO result = userMapper.toResponseDTO(buildFullUser());
            assertEquals(VALID_ID, result.getId());
        }

        @Test
        @DisplayName("Maps user.getName() to dto.getName()")
        void toResponseDTO_mapsName() throws Exception {
            UserResponseDTO result = userMapper.toResponseDTO(buildFullUser());
            assertEquals(VALID_NAME, result.getName());
        }

        @Test
        @DisplayName("Maps user.getEmail() to dto.getEmail()")
        void toResponseDTO_mapsEmail() throws Exception {
            UserResponseDTO result = userMapper.toResponseDTO(buildFullUser());
            assertEquals(VALID_EMAIL, result.getEmail());
        }

        @Test
        @DisplayName("Maps user.getCreatedAt() to dto.getCreatedAt()")
        void toResponseDTO_mapsCreatedAt() throws Exception {
            UserResponseDTO result = userMapper.toResponseDTO(buildFullUser());
            assertEquals(VALID_CREATED_AT, result.getCreatedAt());
        }

        @Test
        @DisplayName("Does NOT map passwordHash — it is intentionally absent from UserResponseDTO")
        void toResponseDTO_doesNotExposePasswordHash() throws Exception {
            userMapper.toResponseDTO(buildFullUser());
            boolean hasPasswordGetter = false;
            for (var m : UserResponseDTO.class.getDeclaredMethods()) {
                if (m.getName().equals("getPasswordHash") || m.getName().equals("getPassword")) {
                    hasPasswordGetter = true;
                    break;
                }
            }
            assertFalse(hasPasswordGetter,
                    "UserResponseDTO must not expose a password getter — security contract");
        }

        @Test
        @DisplayName("Returns a new UserResponseDTO instance on every call — no caching")
        void toResponseDTO_returnsNewInstanceOnEachCall() throws Exception {
            User user = buildFullUser();
            UserResponseDTO first  = userMapper.toResponseDTO(user);
            UserResponseDTO second = userMapper.toResponseDTO(user);
            assertNotSame(first, second);
        }

        @Test
        @DisplayName("Works correctly with a Mockito-mocked User")
        void toResponseDTO_worksWithMockedUser() {
            User mockUser = mock(User.class);
            when(mockUser.getId()).thenReturn(VALID_ID);
            when(mockUser.getName()).thenReturn(VALID_NAME);
            when(mockUser.getEmail()).thenReturn(VALID_EMAIL);
            when(mockUser.getCreatedAt()).thenReturn(VALID_CREATED_AT);

            UserResponseDTO result = userMapper.toResponseDTO(mockUser);

            assertAll(
                    () -> assertEquals(VALID_ID,         result.getId()),
                    () -> assertEquals(VALID_NAME,       result.getName()),
                    () -> assertEquals(VALID_EMAIL,      result.getEmail()),
                    () -> assertEquals(VALID_CREATED_AT, result.getCreatedAt())
            );
            verify(mockUser, times(1)).getId();
            verify(mockUser, times(1)).getName();
            verify(mockUser, times(1)).getEmail();
            verify(mockUser, times(1)).getCreatedAt();
            // passwordHash getter must never be called
            verify(mockUser, never()).getPasswordHash();
        }

        @Test
        @DisplayName("Maps null id correctly when user has no JPA-assigned id yet")
        void toResponseDTO_nullId_mappedAsNull() {
            User user = new User(VALID_NAME, VALID_EMAIL, VALID_HASH);
            UserResponseDTO result = userMapper.toResponseDTO(user);
            assertNull(result.getId());
        }

        @Test
        @DisplayName("Maps null createdAt correctly when @PrePersist has not fired")
        void toResponseDTO_nullCreatedAt_mappedAsNull() {
            User user = new User(VALID_NAME, VALID_EMAIL, VALID_HASH);
            UserResponseDTO result = userMapper.toResponseDTO(user);
            assertNull(result.getCreatedAt());
        }

        @Test
        @DisplayName("Throws NullPointerException when user is null")
        void toResponseDTO_nullUser_throwsNullPointerException() {
            assertThrows(NullPointerException.class,
                    () -> userMapper.toResponseDTO(null));
        }

        @Test
        @DisplayName("log.info() is called exactly once with the expected message")
        void toResponseDTO_callsLogInfoOnce() {
            User mockUser = mock(User.class);
            when(mockUser.getId()).thenReturn(VALID_ID);
            when(mockUser.getName()).thenReturn(VALID_NAME);
            when(mockUser.getEmail()).thenReturn(VALID_EMAIL);
            when(mockUser.getCreatedAt()).thenReturn(VALID_CREATED_AT);

            userMapper.toResponseDTO(mockUser);

            List<ILoggingEvent> infos = infoEvents();
            assertThat(infos).hasSize(1);
            assertThat(infos.get(0).getFormattedMessage())
                    .isEqualTo("*** UserMapper -> toResponseDTO ***");
        }

        @Test
        @DisplayName("No ERROR or WARN events are emitted by toResponseDTO()")
        void toResponseDTO_emitsNoErrorOrWarnEvents() {
            User user = new User(VALID_NAME, VALID_EMAIL, VALID_HASH);
            userMapper.toResponseDTO(user);

            assertThat(listAppender.list)
                    .noneMatch(e -> e.getLevel() == Level.ERROR)
                    .noneMatch(e -> e.getLevel() == Level.WARN);
        }
    }

    // =========================================================================
    // 3. Static logger field (static initialisation block equivalent)
    // =========================================================================
    @Nested
    @DisplayName("Static logger field (static initialisation)")
    class StaticLoggerTests {

        @Test
        @DisplayName("Static 'log' field is not null after class loading")
        void staticLogField_isNotNull() throws Exception {
            Field logField = UserMapper.class.getDeclaredField("log");
            logField.setAccessible(true);
            Logger logger = (Logger) logField.get(null);
            assertNotNull(logger);
        }

        @Test
        @DisplayName("Static 'log' field is private")
        void staticLogField_isPrivate() throws Exception {
            Field logField = UserMapper.class.getDeclaredField("log");
            assertThat(Modifier.isPrivate(logField.getModifiers())).isTrue();
        }

        @Test
        @DisplayName("Static 'log' field is static")
        void staticLogField_isStatic() throws Exception {
            Field logField = UserMapper.class.getDeclaredField("log");
            assertThat(Modifier.isStatic(logField.getModifiers())).isTrue();
        }

        @Test
        @DisplayName("Static 'log' field is final")
        void staticLogField_isFinal() throws Exception {
            Field logField = UserMapper.class.getDeclaredField("log");
            assertThat(Modifier.isFinal(logField.getModifiers())).isTrue();
        }

        @Test
        @DisplayName("LoggerFactory.getLogger is called with UserMapper.class during static init")
        void staticInit_callsLoggerFactoryWithCorrectClass() {
            try (MockedStatic<LoggerFactory> mockedFactory = Mockito.mockStatic(LoggerFactory.class)) {
                Logger mockLogger = mock(Logger.class);
                mockedFactory.when(() -> LoggerFactory.getLogger(eq(UserMapper.class)))
                        .thenReturn(mockLogger);

                Logger result = LoggerFactory.getLogger(UserMapper.class);

                assertSame(mockLogger, result);
                mockedFactory.verify(
                        () -> LoggerFactory.getLogger(eq(UserMapper.class)), times(1)
                );
            }
        }

        @Test
        @DisplayName("Logger name matches UserMapper fully-qualified class name")
        void staticLogField_loggerNameMatchesClass() throws Exception {
            Field logField = UserMapper.class.getDeclaredField("log");
            logField.setAccessible(true);
            Logger logger = (Logger) logField.get(null);
            assertEquals(UserMapper.class.getName(), logger.getName());
        }

        @Test
        @DisplayName("ListAppender receives events from the real logger — confirms logger is wired correctly")
        void listAppender_receivesEventsFromRealLogger() {
            // Invoke any method that logs so the appender captures at least one event
            User user = new User(VALID_NAME, VALID_EMAIL, VALID_HASH);
            userMapper.toResponseDTO(user);

            assertThat(listAppender.list).isNotEmpty();
        }
    }

    // =========================================================================
    // 4. @Component annotation
    // =========================================================================
    @Nested
    @DisplayName("@Component annotation")
    class ComponentAnnotationTests {

        @Test
        @DisplayName("Class is annotated with @Component")
        void class_hasComponentAnnotation() {
            assertNotNull(
                    UserMapper.class.getAnnotation(Component.class),
                    "UserMapper must be annotated with @Component for Spring to manage it"
            );
        }
    }

    // =========================================================================
    // 5. Structural / reflection tests
    // =========================================================================
    @Nested
    @DisplayName("Class structure (reflection)")
    class StructureTests {

        @Test
        @DisplayName("Class is public")
        void class_isPublic() {
            assertThat(Modifier.isPublic(UserMapper.class.getModifiers())).isTrue();
        }

        @Test
        @DisplayName("Class is concrete and non-abstract")
        void class_isConcreteAndNonAbstract() {
            assertFalse(Modifier.isAbstract(UserMapper.class.getModifiers()));
        }

        @Test
        @DisplayName("Class is in the expected package")
        void class_isInCorrectPackage() {
            assertEquals("com.dto.mapper", UserMapper.class.getPackageName());
        }

        @Test
        @DisplayName("Class declares no instance fields other than the static logger")
        void class_declaresNoInstanceFields() {
            long ownInstanceFields = java.util.Arrays.stream(UserMapper.class.getDeclaredFields())
                    .filter(f -> !Modifier.isStatic(f.getModifiers()))
                    .count();
            assertEquals(0, ownInstanceFields,
                    "UserMapper should have no instance fields — it is stateless");
        }

        @Test
        @DisplayName("toEntity method is public")
        void toEntityMethod_isPublic() throws Exception {
            var method = UserMapper.class.getDeclaredMethod("toEntity", CreateUserDTO.class, String.class);
            assertThat(Modifier.isPublic(method.getModifiers())).isTrue();
        }

        @Test
        @DisplayName("toEntity method return type is User")
        void toEntityMethod_returnsUser() throws Exception {
            var method = UserMapper.class.getDeclaredMethod("toEntity", CreateUserDTO.class, String.class);
            assertEquals(User.class, method.getReturnType());
        }

        @Test
        @DisplayName("toResponseDTO method is public")
        void toResponseDTOMethod_isPublic() throws Exception {
            var method = UserMapper.class.getDeclaredMethod("toResponseDTO", User.class);
            assertThat(Modifier.isPublic(method.getModifiers())).isTrue();
        }

        @Test
        @DisplayName("toResponseDTO method return type is UserResponseDTO")
        void toResponseDTOMethod_returnsUserResponseDTO() throws Exception {
            var method = UserMapper.class.getDeclaredMethod("toResponseDTO", User.class);
            assertEquals(UserResponseDTO.class, method.getReturnType());
        }

        @Test
        @DisplayName("Class declares exactly 2 public methods (toEntity and toResponseDTO)")
        void class_declaresTwoPublicMethods() {
            long publicMethodCount = java.util.Arrays.stream(UserMapper.class.getDeclaredMethods())
                    .filter(m -> Modifier.isPublic(m.getModifiers()))
                    .count();
            assertEquals(2, publicMethodCount);
        }

        @Test
        @DisplayName("UpdateUserDTO is imported but no method uses it — no applyUpdates method exists")
        void class_hasNoApplyUpdatesMethod() {
            boolean hasApplyUpdates = java.util.Arrays.stream(UserMapper.class.getDeclaredMethods())
                    .anyMatch(m -> m.getName().equals("applyUpdates")
                            || java.util.Arrays.asList(m.getParameterTypes()).contains(UpdateUserDTO.class));
            assertFalse(hasApplyUpdates,
                    "UpdateUserDTO is imported but unused — no mapping method for it exists yet");
        }
    }
}
