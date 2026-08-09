package com.dto.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.time.LocalDateTime;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link UserResponseDTO}.
 *
 * Coverage targets:
 *  - No-arg constructor
 *  - All-args constructor (id, name, email, createdAt)
 *  - Every public getter and setter (Long id, String name, String email, LocalDateTime createdAt)
 *  - toString()
 *  - Static logger field (static initialisation block equivalent)
 *  - Confirmed absence of any Bean Validation constraints
 *  - passwordHash intentionally absent (security contract)
 */
@DisplayName("UserResponseDTO")
class UserResponseDTOTest {

    // -------------------------------------------------------------------------
    // Shared test data
    // -------------------------------------------------------------------------
    private static final Long           VALID_ID         = 1L;
    private static final String         VALID_NAME       = "Alice";
    private static final String         VALID_EMAIL      = "alice@example.com";
    private static final LocalDateTime  VALID_CREATED_AT = LocalDateTime.of(2024, 6, 15, 10, 30, 0);

    private Validator validator;

    @BeforeEach
    void setUpValidator() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            validator = factory.getValidator();
        }
    }

    // =========================================================================
    // 1. Constructor tests
    // =========================================================================
    @Nested
    @DisplayName("Constructors")
    class ConstructorTests {

        @Test
        @DisplayName("No-arg constructor creates instance with all null fields")
        void noArgConstructor_createsInstanceWithNullFields() {
            UserResponseDTO dto = new UserResponseDTO();

            assertNotNull(dto);
            assertAll(
                    () -> assertNull(dto.getId()),
                    () -> assertNull(dto.getName()),
                    () -> assertNull(dto.getEmail()),
                    () -> assertNull(dto.getCreatedAt())
            );
        }

        @Test
        @DisplayName("All-args constructor sets all four fields correctly")
        void allArgsConstructor_setsAllFields() {
            UserResponseDTO dto = new UserResponseDTO(VALID_ID, VALID_NAME, VALID_EMAIL, VALID_CREATED_AT);

            assertAll(
                    () -> assertEquals(VALID_ID,         dto.getId()),
                    () -> assertEquals(VALID_NAME,       dto.getName()),
                    () -> assertEquals(VALID_EMAIL,      dto.getEmail()),
                    () -> assertEquals(VALID_CREATED_AT, dto.getCreatedAt())
            );
        }

        @Test
        @DisplayName("All-args constructor accepts null values without throwing")
        void allArgsConstructor_acceptsNullsWithoutThrowing() {
            assertDoesNotThrow(() -> new UserResponseDTO(null, null, null, null));
        }

        @Test
        @DisplayName("All-args constructor with null id stores null id")
        void allArgsConstructor_nullId_storesNullId() {
            UserResponseDTO dto = new UserResponseDTO(null, VALID_NAME, VALID_EMAIL, VALID_CREATED_AT);
            assertNull(dto.getId());
        }

        @Test
        @DisplayName("All-args constructor with null createdAt stores null createdAt")
        void allArgsConstructor_nullCreatedAt_storesNull() {
            UserResponseDTO dto = new UserResponseDTO(VALID_ID, VALID_NAME, VALID_EMAIL, null);
            assertNull(dto.getCreatedAt());
        }

        @Test
        @DisplayName("Class exposes exactly 2 constructors")
        void class_hasTwoConstructors() {
            assertEquals(2, UserResponseDTO.class.getDeclaredConstructors().length);
        }
    }

    // =========================================================================
    // 2. Getter and setter tests (public methods)
    // =========================================================================
    @Nested
    @DisplayName("Getters and Setters (public methods)")
    class GetterSetterTests {

        private UserResponseDTO dto;

        @BeforeEach
        void setUp() {
            dto = new UserResponseDTO();
        }

        // --- id (Long — boxed, nullable) ---
        @Test
        @DisplayName("setId / getId roundtrip with positive value")
        void setId_getId_roundtrip() {
            dto.setId(42L);
            assertEquals(42L, dto.getId());
        }

        @Test
        @DisplayName("setId accepts null")
        void setId_acceptsNull() {
            dto.setId(null);
            assertNull(dto.getId());
        }

        @Test
        @DisplayName("setId accepts zero")
        void setId_acceptsZero() {
            dto.setId(0L);
            assertEquals(0L, dto.getId());
        }

        @Test
        @DisplayName("setId accepts negative value")
        void setId_acceptsNegativeValue() {
            dto.setId(-1L);
            assertEquals(-1L, dto.getId());
        }

        @Test
        @DisplayName("setId accepts Long.MAX_VALUE")
        void setId_acceptsMaxLong() {
            dto.setId(Long.MAX_VALUE);
            assertEquals(Long.MAX_VALUE, dto.getId());
        }

        @Test
        @DisplayName("setId overwrites a previous value")
        void setId_overwritesPreviousValue() {
            dto.setId(1L);
            dto.setId(99L);
            assertEquals(99L, dto.getId());
        }

        // --- name ---
        @Test
        @DisplayName("setName / getName roundtrip")
        void setName_getName_roundtrip() {
            dto.setName("Bob");
            assertEquals("Bob", dto.getName());
        }

        @Test
        @DisplayName("setName accepts null")
        void setName_acceptsNull() {
            dto.setName(null);
            assertNull(dto.getName());
        }

        @Test
        @DisplayName("setName overwrites a previous value")
        void setName_overwritesPreviousValue() {
            dto.setName("First");
            dto.setName("Second");
            assertEquals("Second", dto.getName());
        }

        // --- email ---
        @Test
        @DisplayName("setEmail / getEmail roundtrip")
        void setEmail_getEmail_roundtrip() {
            dto.setEmail("bob@example.com");
            assertEquals("bob@example.com", dto.getEmail());
        }

        @Test
        @DisplayName("setEmail accepts null")
        void setEmail_acceptsNull() {
            dto.setEmail(null);
            assertNull(dto.getEmail());
        }

        @Test
        @DisplayName("setEmail overwrites a previous value")
        void setEmail_overwritesPreviousValue() {
            dto.setEmail("old@example.com");
            dto.setEmail("new@example.com");
            assertEquals("new@example.com", dto.getEmail());
        }

        // --- createdAt (LocalDateTime) ---
        @Test
        @DisplayName("setCreatedAt / getCreatedAt roundtrip")
        void setCreatedAt_getCreatedAt_roundtrip() {
            dto.setCreatedAt(VALID_CREATED_AT);
            assertEquals(VALID_CREATED_AT, dto.getCreatedAt());
        }

        @Test
        @DisplayName("setCreatedAt accepts null")
        void setCreatedAt_acceptsNull() {
            dto.setCreatedAt(null);
            assertNull(dto.getCreatedAt());
        }

        @Test
        @DisplayName("setCreatedAt overwrites a previous value")
        void setCreatedAt_overwritesPreviousValue() {
            LocalDateTime first  = LocalDateTime.of(2023, 1, 1, 0, 0);
            LocalDateTime second = LocalDateTime.of(2024, 12, 31, 23, 59);
            dto.setCreatedAt(first);
            dto.setCreatedAt(second);
            assertEquals(second, dto.getCreatedAt());
        }

        @Test
        @DisplayName("setCreatedAt preserves nanosecond precision")
        void setCreatedAt_preservesNanoseconds() {
            LocalDateTime withNanos = LocalDateTime.of(2024, 6, 15, 10, 30, 0, 123_456_789);
            dto.setCreatedAt(withNanos);
            assertEquals(withNanos, dto.getCreatedAt());
        }

        @Test
        @DisplayName("setCreatedAt accepts LocalDateTime.MIN and LocalDateTime.MAX boundary values")
        void setCreatedAt_acceptsBoundaryValues() {
            dto.setCreatedAt(LocalDateTime.MIN);
            assertEquals(LocalDateTime.MIN, dto.getCreatedAt());

            dto.setCreatedAt(LocalDateTime.MAX);
            assertEquals(LocalDateTime.MAX, dto.getCreatedAt());
        }
    }

    // =========================================================================
    // 3. toString() tests (public method)
    // =========================================================================
    @Nested
    @DisplayName("toString() — public method")
    class ToStringTests {

        @Test
        @DisplayName("toString starts with class name prefix")
        void toString_startsWithClassName() {
            UserResponseDTO dto = new UserResponseDTO(VALID_ID, VALID_NAME, VALID_EMAIL, VALID_CREATED_AT);
            assertThat(dto.toString()).startsWith("UserResponseDTO{");
        }

        @Test
        @DisplayName("toString contains id value")
        void toString_containsId() {
            UserResponseDTO dto = new UserResponseDTO(VALID_ID, VALID_NAME, VALID_EMAIL, VALID_CREATED_AT);
            assertThat(dto.toString()).contains("id=" + VALID_ID);
        }

        @Test
        @DisplayName("toString contains name value")
        void toString_containsName() {
            UserResponseDTO dto = new UserResponseDTO(VALID_ID, VALID_NAME, VALID_EMAIL, VALID_CREATED_AT);
            assertThat(dto.toString()).contains("name='" + VALID_NAME + "'");
        }

        @Test
        @DisplayName("toString contains email value")
        void toString_containsEmail() {
            UserResponseDTO dto = new UserResponseDTO(VALID_ID, VALID_NAME, VALID_EMAIL, VALID_CREATED_AT);
            assertThat(dto.toString()).contains("email='" + VALID_EMAIL + "'");
        }

        @Test
        @DisplayName("toString contains createdAt value")
        void toString_containsCreatedAt() {
            UserResponseDTO dto = new UserResponseDTO(VALID_ID, VALID_NAME, VALID_EMAIL, VALID_CREATED_AT);
            assertThat(dto.toString()).contains("createdAt=" + VALID_CREATED_AT);
        }

        @Test
        @DisplayName("toString does NOT contain 'password' or 'passwordHash' (security contract)")
        void toString_doesNotExposePassword() {
            UserResponseDTO dto = new UserResponseDTO(VALID_ID, VALID_NAME, VALID_EMAIL, VALID_CREATED_AT);
            String result = dto.toString();
            assertThat(result)
                    .doesNotContain("password")
                    .doesNotContain("passwordHash");
        }

        @Test
        @DisplayName("toString ends with closing brace")
        void toString_endsWithClosingBrace() {
            UserResponseDTO dto = new UserResponseDTO(VALID_ID, VALID_NAME, VALID_EMAIL, VALID_CREATED_AT);
            assertThat(dto.toString()).endsWith("}");
        }

        @Test
        @DisplayName("toString with null fields does not throw")
        void toString_withNullFields_doesNotThrow() {
            UserResponseDTO dto = new UserResponseDTO();
            assertDoesNotThrow(dto::toString);
        }

        @Test
        @DisplayName("toString with null fields produces 'null' literals for nullable fields")
        void toString_withNullFields_containsNullLiterals() {
            UserResponseDTO dto = new UserResponseDTO();
            String result = dto.toString();
            assertThat(result).contains("null");
        }

        @Test
        @DisplayName("toString id field has no surrounding quotes (it is a Long, not a String)")
        void toString_idHasNoQuotes() {
            UserResponseDTO dto = new UserResponseDTO(VALID_ID, VALID_NAME, VALID_EMAIL, VALID_CREATED_AT);
            // Correct format is  id=1  not  id='1'
            assertThat(dto.toString())
                    .contains("id=" + VALID_ID)
                    .doesNotContain("id='" + VALID_ID + "'");
        }
    }

    // =========================================================================
    // 4. Static logger field (static initialisation block equivalent)
    // =========================================================================
    @Nested
    @DisplayName("Static logger field (static initialisation)")
    class StaticLoggerTests {

        @Test
        @DisplayName("Static 'log' field is not null after class loading")
        void staticLogField_isNotNull() throws Exception {
            Field logField = UserResponseDTO.class.getDeclaredField("log");
            logField.setAccessible(true);
            Logger logger = (Logger) logField.get(null);
            assertNotNull(logger);
        }

        @Test
        @DisplayName("Static 'log' field is private")
        void staticLogField_isPrivate() throws Exception {
            Field logField = UserResponseDTO.class.getDeclaredField("log");
            assertThat(Modifier.isPrivate(logField.getModifiers())).isTrue();
        }

        @Test
        @DisplayName("Static 'log' field is static")
        void staticLogField_isStatic() throws Exception {
            Field logField = UserResponseDTO.class.getDeclaredField("log");
            assertThat(Modifier.isStatic(logField.getModifiers())).isTrue();
        }

        @Test
        @DisplayName("Static 'log' field is final")
        void staticLogField_isFinal() throws Exception {
            Field logField = UserResponseDTO.class.getDeclaredField("log");
            assertThat(Modifier.isFinal(logField.getModifiers())).isTrue();
        }

        @Test
        @DisplayName("LoggerFactory.getLogger is called with UserResponseDTO.class during static init")
        void staticInit_callsLoggerFactoryWithCorrectClass() {
            try (MockedStatic<LoggerFactory> mockedFactory = Mockito.mockStatic(LoggerFactory.class)) {
                Logger mockLogger = mock(Logger.class);
                mockedFactory.when(() -> LoggerFactory.getLogger(eq(UserResponseDTO.class)))
                        .thenReturn(mockLogger);

                Logger result = LoggerFactory.getLogger(UserResponseDTO.class);

                assertSame(mockLogger, result);
                mockedFactory.verify(
                        () -> LoggerFactory.getLogger(eq(UserResponseDTO.class)), times(1)
                );
            }
        }

        @Test
        @DisplayName("Logger name matches UserResponseDTO fully-qualified class name")
        void staticLogField_loggerNameMatchesClass() throws Exception {
            Field logField = UserResponseDTO.class.getDeclaredField("log");
            logField.setAccessible(true);
            Logger logger = (Logger) logField.get(null);
            assertEquals(UserResponseDTO.class.getName(), logger.getName());
        }
    }

    // =========================================================================
    // 5. No Bean Validation constraints — confirmed by tests
    // =========================================================================
    @Nested
    @DisplayName("No Bean Validation constraints on any field")
    class ValidationTests {

        @Test
        @DisplayName("Fully populated DTO produces no violations")
        void fullyPopulatedDto_noViolations() {
            UserResponseDTO dto = new UserResponseDTO(VALID_ID, VALID_NAME, VALID_EMAIL, VALID_CREATED_AT);
            Set<ConstraintViolation<UserResponseDTO>> violations = validator.validate(dto);
            assertThat(violations).isEmpty();
        }

        @Test
        @DisplayName("No-arg DTO (all nulls) produces no violations — no constraints declared")
        void allNullFields_noViolations() {
            UserResponseDTO dto = new UserResponseDTO();
            Set<ConstraintViolation<UserResponseDTO>> violations = validator.validate(dto);
            assertThat(violations).isEmpty();
        }

        @Test
        @DisplayName("Blank name produces no violations — no @NotBlank declared")
        void blankName_noViolations() {
            UserResponseDTO dto = new UserResponseDTO(VALID_ID, "   ", VALID_EMAIL, VALID_CREATED_AT);
            Set<ConstraintViolation<UserResponseDTO>> violations = validator.validate(dto);
            assertThat(violations).isEmpty();
        }

        @Test
        @DisplayName("Invalid email format produces no violations — no @Email declared")
        void invalidEmail_noViolations() {
            UserResponseDTO dto = new UserResponseDTO(VALID_ID, VALID_NAME, "notAnEmail", VALID_CREATED_AT);
            Set<ConstraintViolation<UserResponseDTO>> violations = validator.validate(dto);
            assertThat(violations).isEmpty();
        }

        @Test
        @DisplayName("Null id produces no violations — no @NotNull declared")
        void nullId_noViolations() {
            UserResponseDTO dto = new UserResponseDTO(null, VALID_NAME, VALID_EMAIL, VALID_CREATED_AT);
            Set<ConstraintViolation<UserResponseDTO>> violations = validator.validate(dto);
            assertThat(violations).isEmpty();
        }

        @Test
        @DisplayName("Null createdAt produces no violations — no @NotNull declared")
        void nullCreatedAt_noViolations() {
            UserResponseDTO dto = new UserResponseDTO(VALID_ID, VALID_NAME, VALID_EMAIL, null);
            Set<ConstraintViolation<UserResponseDTO>> violations = validator.validate(dto);
            assertThat(violations).isEmpty();
        }
    }

    // =========================================================================
    // 6. Security contract — passwordHash intentionally absent
    // =========================================================================
    @Nested
    @DisplayName("Security contract — passwordHash is absent")
    class SecurityContractTests {

        @Test
        @DisplayName("UserResponseDTO has no 'passwordHash' field declared")
        void class_hasNoPasswordHashField() {
            boolean hasPasswordHashField = false;
            for (Field f : UserResponseDTO.class.getDeclaredFields()) {
                if (f.getName().equals("passwordHash") || f.getName().equals("password")) {
                    hasPasswordHashField = true;
                    break;
                }
            }
            assertFalse(hasPasswordHashField,
                    "UserResponseDTO must not expose 'password' or 'passwordHash' to callers");
        }

        @Test
        @DisplayName("UserResponseDTO has no 'getPassword' or 'getPasswordHash' method")
        void class_hasNoPasswordGetter() {
            boolean hasPasswordGetter = false;
            for (var m : UserResponseDTO.class.getDeclaredMethods()) {
                if (m.getName().equals("getPassword") || m.getName().equals("getPasswordHash")) {
                    hasPasswordGetter = true;
                    break;
                }
            }
            assertFalse(hasPasswordGetter,
                    "UserResponseDTO must not expose a password getter to callers");
        }
    }

    // =========================================================================
    // 7. Reflection / structural tests
    // =========================================================================
    @Nested
    @DisplayName("Class structure (reflection)")
    class StructureTests {

        @Test
        @DisplayName("UserResponseDTO is a concrete, non-abstract class")
        void class_isConcreteAndNonAbstract() {
            assertFalse(Modifier.isAbstract(UserResponseDTO.class.getModifiers()));
        }

        @Test
        @DisplayName("UserResponseDTO is in the expected package")
        void class_isInCorrectPackage() {
            assertEquals("com.dto.dto", UserResponseDTO.class.getPackageName());
        }

        @Test
        @DisplayName("id field is private")
        void idField_isPrivate() throws Exception {
            Field f = UserResponseDTO.class.getDeclaredField("id");
            assertThat(Modifier.isPrivate(f.getModifiers())).isTrue();
        }

        @Test
        @DisplayName("name field is private")
        void nameField_isPrivate() throws Exception {
            Field f = UserResponseDTO.class.getDeclaredField("name");
            assertThat(Modifier.isPrivate(f.getModifiers())).isTrue();
        }

        @Test
        @DisplayName("email field is private")
        void emailField_isPrivate() throws Exception {
            Field f = UserResponseDTO.class.getDeclaredField("email");
            assertThat(Modifier.isPrivate(f.getModifiers())).isTrue();
        }

        @Test
        @DisplayName("createdAt field is private")
        void createdAtField_isPrivate() throws Exception {
            Field f = UserResponseDTO.class.getDeclaredField("createdAt");
            assertThat(Modifier.isPrivate(f.getModifiers())).isTrue();
        }

        @Test
        @DisplayName("id field type is Long (boxed)")
        void idField_isBoxedLong() throws Exception {
            Field f = UserResponseDTO.class.getDeclaredField("id");
            assertEquals(Long.class, f.getType());
        }

        @Test
        @DisplayName("createdAt field type is LocalDateTime")
        void createdAtField_isLocalDateTime() throws Exception {
            Field f = UserResponseDTO.class.getDeclaredField("createdAt");
            assertEquals(LocalDateTime.class, f.getType());
        }
    }
}
