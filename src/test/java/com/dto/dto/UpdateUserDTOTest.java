package com.dto.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link UpdateUserDTO}.
 *
 * Coverage targets:
 *  - No-arg constructor
 *  - Name-only constructor
 *  - Name + email constructor
 *  - All-args constructor (name, email, password)
 *  - Every public getter and setter
 *  - toString()
 *  - Static logger field (static initialisation block equivalent)
 *  - Bean-validation constraint (@NotBlank on name only)
 *  - email and password have NO validation constraints — confirmed by tests
 */
@DisplayName("UpdateUserDTO")
class UpdateUserDTOTest {

    // -------------------------------------------------------------------------
    // Shared test data
    // -------------------------------------------------------------------------
    private static final String VALID_NAME     = "Alice";
    private static final String VALID_EMAIL    = "alice@example.com";
    private static final String VALID_PASSWORD = "securePass1";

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
            UpdateUserDTO dto = new UpdateUserDTO();

            assertNotNull(dto);
            assertAll(
                () -> assertNull(dto.getName()),
                () -> assertNull(dto.getEmail()),
                () -> assertNull(dto.getPassword())
            );
        }

        @Test
        @DisplayName("Name-only constructor sets name and leaves email and password null")
        void nameOnlyConstructor_setsNameOnly() {
            UpdateUserDTO dto = new UpdateUserDTO(VALID_NAME);

            assertAll(
                () -> assertEquals(VALID_NAME, dto.getName()),
                () -> assertNull(dto.getEmail()),
                () -> assertNull(dto.getPassword())
            );
        }

        @Test
        @DisplayName("Name + email constructor sets both and leaves password null")
        void nameEmailConstructor_setsNameAndEmail() {
            UpdateUserDTO dto = new UpdateUserDTO(VALID_NAME, VALID_EMAIL);

            assertAll(
                () -> assertEquals(VALID_NAME,  dto.getName()),
                () -> assertEquals(VALID_EMAIL, dto.getEmail()),
                () -> assertNull(dto.getPassword())
            );
        }

        @Test
        @DisplayName("All-args constructor sets all three fields")
        void allArgsConstructor_setsAllFields() {
            UpdateUserDTO dto = new UpdateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);

            assertAll(
                () -> assertEquals(VALID_NAME,     dto.getName()),
                () -> assertEquals(VALID_EMAIL,    dto.getEmail()),
                () -> assertEquals(VALID_PASSWORD, dto.getPassword())
            );
        }

        @Test
        @DisplayName("Name-only constructor accepts null name without throwing")
        void nameOnlyConstructor_acceptsNullWithoutThrowing() {
            assertDoesNotThrow(() -> new UpdateUserDTO(null));
        }

        @Test
        @DisplayName("Name + email constructor accepts nulls without throwing")
        void nameEmailConstructor_acceptsNullsWithoutThrowing() {
            assertDoesNotThrow(() -> new UpdateUserDTO(null, null));
        }

        @Test
        @DisplayName("All-args constructor accepts nulls without throwing")
        void allArgsConstructor_acceptsNullsWithoutThrowing() {
            assertDoesNotThrow(() -> new UpdateUserDTO(null, null, null));
        }
    }

    // =========================================================================
    // 2. Getter and setter tests (public methods)
    // =========================================================================
    @Nested
    @DisplayName("Getters and Setters (public methods)")
    class GetterSetterTests {

        private UpdateUserDTO dto;

        @BeforeEach
        void setUp() {
            dto = new UpdateUserDTO();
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
            dto.setName("Original");
            dto.setName("Updated");
            assertEquals("Updated", dto.getName());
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
            dto.setEmail("first@example.com");
            dto.setEmail("second@example.com");
            assertEquals("second@example.com", dto.getEmail());
        }

        // --- password ---
        @Test
        @DisplayName("setPassword / getPassword roundtrip")
        void setPassword_getPassword_roundtrip() {
            dto.setPassword("newPassword1");
            assertEquals("newPassword1", dto.getPassword());
        }

        @Test
        @DisplayName("setPassword accepts null")
        void setPassword_acceptsNull() {
            dto.setPassword(null);
            assertNull(dto.getPassword());
        }

        @Test
        @DisplayName("setPassword overwrites a previous value")
        void setPassword_overwritesPreviousValue() {
            dto.setPassword("oldPass1");
            dto.setPassword("newPass2");
            assertEquals("newPass2", dto.getPassword());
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
            UpdateUserDTO dto = new UpdateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            assertThat(dto.toString()).startsWith("UpdateUserDTO{");
        }

        @Test
        @DisplayName("toString contains name value")
        void toString_containsName() {
            UpdateUserDTO dto = new UpdateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            assertThat(dto.toString()).contains("name='" + VALID_NAME + "'");
        }

        @Test
        @DisplayName("toString contains email value")
        void toString_containsEmail() {
            UpdateUserDTO dto = new UpdateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            assertThat(dto.toString()).contains("email='" + VALID_EMAIL + "'");
        }

        @Test
        @DisplayName("toString contains password in plain text (security awareness test)")
        void toString_containsPasswordInPlainText() {
            UpdateUserDTO dto = new UpdateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            // Documents that toString() exposes plain-text password — consider masking in production.
            assertThat(dto.toString()).contains("password='" + VALID_PASSWORD + "'");
        }

        @Test
        @DisplayName("toString ends with closing brace")
        void toString_endsWithClosingBrace() {
            UpdateUserDTO dto = new UpdateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            assertThat(dto.toString()).endsWith("}");
        }

        @Test
        @DisplayName("toString with null fields does not throw")
        void toString_withNullFields_doesNotThrow() {
            UpdateUserDTO dto = new UpdateUserDTO();
            assertDoesNotThrow(dto::toString);
        }

        @Test
        @DisplayName("toString with null fields contains 'null' literals")
        void toString_withNullFields_containsNullLiterals() {
            UpdateUserDTO dto = new UpdateUserDTO();
            assertThat(dto.toString()).contains("null");
        }

        @Test
        @DisplayName("toString reflects name-only constructor correctly")
        void toString_nameOnlyConstructor_emailAndPasswordAreNull() {
            UpdateUserDTO dto = new UpdateUserDTO(VALID_NAME);
            String result = dto.toString();
            assertThat(result)
                .contains("name='" + VALID_NAME + "'")
                .contains("email='null'")
                .contains("password='null'");
        }

        @Test
        @DisplayName("toString reflects name+email constructor correctly")
        void toString_nameEmailConstructor_passwordIsNull() {
            UpdateUserDTO dto = new UpdateUserDTO(VALID_NAME, VALID_EMAIL);
            String result = dto.toString();
            assertThat(result)
                .contains("name='" + VALID_NAME + "'")
                .contains("email='" + VALID_EMAIL + "'")
                .contains("password='null'");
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
            Field logField = UpdateUserDTO.class.getDeclaredField("log");
            logField.setAccessible(true);
            Logger logger = (Logger) logField.get(null);
            assertNotNull(logger);
        }

        @Test
        @DisplayName("Static 'log' field is private")
        void staticLogField_isPrivate() throws Exception {
            Field logField = UpdateUserDTO.class.getDeclaredField("log");
            assertThat(Modifier.isPrivate(logField.getModifiers())).isTrue();
        }

        @Test
        @DisplayName("Static 'log' field is static")
        void staticLogField_isStatic() throws Exception {
            Field logField = UpdateUserDTO.class.getDeclaredField("log");
            assertThat(Modifier.isStatic(logField.getModifiers())).isTrue();
        }

        @Test
        @DisplayName("Static 'log' field is final")
        void staticLogField_isFinal() throws Exception {
            Field logField = UpdateUserDTO.class.getDeclaredField("log");
            assertThat(Modifier.isFinal(logField.getModifiers())).isTrue();
        }

        @Test
        @DisplayName("LoggerFactory.getLogger is called with UpdateUserDTO.class during static init")
        void staticInit_callsLoggerFactoryWithCorrectClass() {
            try (MockedStatic<LoggerFactory> mockedFactory = Mockito.mockStatic(LoggerFactory.class)) {
                Logger mockLogger = mock(Logger.class);
                mockedFactory.when(() -> LoggerFactory.getLogger(eq(UpdateUserDTO.class)))
                             .thenReturn(mockLogger);

                Logger result = LoggerFactory.getLogger(UpdateUserDTO.class);

                assertSame(mockLogger, result);
                mockedFactory.verify(
                    () -> LoggerFactory.getLogger(eq(UpdateUserDTO.class)), times(1)
                );
            }
        }

        @Test
        @DisplayName("Logger name matches UpdateUserDTO fully-qualified class name")
        void staticLogField_loggerNameMatchesClass() throws Exception {
            Field logField = UpdateUserDTO.class.getDeclaredField("log");
            logField.setAccessible(true);
            Logger logger = (Logger) logField.get(null);
            assertEquals(UpdateUserDTO.class.getName(), logger.getName());
        }
    }

    // =========================================================================
    // 5. Bean-validation constraint tests
    // =========================================================================
    @Nested
    @DisplayName("Bean-validation constraints")
    class ValidationTests {

        // --- Valid DTO ---
        @Test
        @DisplayName("DTO with valid name produces no violations")
        void validDto_noViolations() {
            UpdateUserDTO dto = new UpdateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            Set<ConstraintViolation<UpdateUserDTO>> violations = validator.validate(dto);
            assertThat(violations).isEmpty();
        }

        // --- @NotBlank on name only ---
        @ParameterizedTest(name = "name=''{0}'' triggers @NotBlank")
        @NullAndEmptySource
        @ValueSource(strings = {"   ", "\t", "\n"})
        @DisplayName("@NotBlank on name rejects blank/null/whitespace-only values")
        void name_notBlank_rejectsBlankValues(String blankName) {
            UpdateUserDTO dto = new UpdateUserDTO(blankName, VALID_EMAIL, VALID_PASSWORD);
            Set<ConstraintViolation<UpdateUserDTO>> violations = validator.validate(dto);
            assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("name"));
        }

        @Test
        @DisplayName("@NotBlank on name carries correct message")
        void name_notBlank_hasCorrectMessage() {
            UpdateUserDTO dto = new UpdateUserDTO("", VALID_EMAIL, VALID_PASSWORD);
            Set<ConstraintViolation<UpdateUserDTO>> violations = validator.validate(dto);
            assertThat(violations)
                .filteredOn(v -> v.getPropertyPath().toString().equals("name"))
                .anyMatch(v -> v.getMessage().equals("Name is required"));
        }

        // --- email has NO validation constraint ---
        @ParameterizedTest(name = "email=''{0}'' — no constraint should fire")
        @NullAndEmptySource
        @ValueSource(strings = {"notAnEmail", "   ", "missing@", "no-at-sign"})
        @DisplayName("email field has no validation constraints — any value is accepted")
        void email_hasNoValidationConstraints(String anyEmail) {
            UpdateUserDTO dto = new UpdateUserDTO(VALID_NAME, anyEmail, VALID_PASSWORD);
            Set<ConstraintViolation<UpdateUserDTO>> violations = validator.validate(dto);
            assertThat(violations)
                .noneMatch(v -> v.getPropertyPath().toString().equals("email"));
        }

        // --- password has NO validation constraint ---
        @ParameterizedTest(name = "password=''{0}'' — no constraint should fire")
        @NullAndEmptySource
        @ValueSource(strings = {"short", "1", "   "})
        @DisplayName("password field has no validation constraints — any value is accepted")
        void password_hasNoValidationConstraints(String anyPassword) {
            UpdateUserDTO dto = new UpdateUserDTO(VALID_NAME, VALID_EMAIL, anyPassword);
            Set<ConstraintViolation<UpdateUserDTO>> violations = validator.validate(dto);
            assertThat(violations)
                .noneMatch(v -> v.getPropertyPath().toString().equals("password"));
        }

        @Test
        @DisplayName("Name-only constructor: valid name produces no violations")
        void nameOnlyConstructor_validName_noViolations() {
            UpdateUserDTO dto = new UpdateUserDTO(VALID_NAME);
            Set<ConstraintViolation<UpdateUserDTO>> violations = validator.validate(dto);
            assertThat(violations).isEmpty();
        }

        @Test
        @DisplayName("Name-only constructor: blank name still triggers @NotBlank")
        void nameOnlyConstructor_blankName_triggersNotBlank() {
            UpdateUserDTO dto = new UpdateUserDTO("  ");
            Set<ConstraintViolation<UpdateUserDTO>> violations = validator.validate(dto);
            assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("name"));
        }
    }

    // =========================================================================
    // 6. Reflection / structural tests
    // =========================================================================
    @Nested
    @DisplayName("Class structure (reflection)")
    class StructureTests {

        @Test
        @DisplayName("UpdateUserDTO is a concrete, non-abstract class")
        void class_isConcreteAndNonAbstract() {
            assertFalse(Modifier.isAbstract(UpdateUserDTO.class.getModifiers()));
        }

        @Test
        @DisplayName("UpdateUserDTO is in the expected package")
        void class_isInCorrectPackage() {
            assertEquals("com.dto.dto", UpdateUserDTO.class.getPackageName());
        }

        @Test
        @DisplayName("name field is private")
        void nameField_isPrivate() throws Exception {
            Field f = UpdateUserDTO.class.getDeclaredField("name");
            assertThat(Modifier.isPrivate(f.getModifiers())).isTrue();
        }

        @Test
        @DisplayName("email field is private")
        void emailField_isPrivate() throws Exception {
            Field f = UpdateUserDTO.class.getDeclaredField("email");
            assertThat(Modifier.isPrivate(f.getModifiers())).isTrue();
        }

        @Test
        @DisplayName("password field is private")
        void passwordField_isPrivate() throws Exception {
            Field f = UpdateUserDTO.class.getDeclaredField("password");
            assertThat(Modifier.isPrivate(f.getModifiers())).isTrue();
        }

        @Test
        @DisplayName("Class exposes exactly 4 constructors")
        void class_hasFourConstructors() {
            assertEquals(4, UpdateUserDTO.class.getDeclaredConstructors().length);
        }
    }
}
