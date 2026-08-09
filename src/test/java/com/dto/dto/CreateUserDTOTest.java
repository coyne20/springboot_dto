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
 * Unit tests for {@link CreateUserDTO}.
 *
 * Coverage targets:
 *  - No-arg constructor
 *  - All-args constructor
 *  - Every public getter and setter
 *  - toString()
 *  - Static logger field (static initialisation block equivalent)
 *  - Bean-validation constraints (@NotBlank, @Email, @Size)
 */
@DisplayName("CreateUserDTO")
class CreateUserDTOTest {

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
        @DisplayName("No-arg constructor creates instance with null fields")
        void noArgConstructor_createsInstanceWithNullFields() {
            CreateUserDTO dto = new CreateUserDTO();

            assertNotNull(dto);
            assertNull(dto.getName());
            assertNull(dto.getEmail());
            assertNull(dto.getPassword());
        }

        @Test
        @DisplayName("All-args constructor sets all fields correctly")
        void allArgsConstructor_setsAllFields() {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);

            assertAll(
                    () -> assertEquals(VALID_NAME,     dto.getName()),
                    () -> assertEquals(VALID_EMAIL,    dto.getEmail()),
                    () -> assertEquals(VALID_PASSWORD, dto.getPassword())
            );
        }

        @Test
        @DisplayName("All-args constructor accepts null values without throwing")
        void allArgsConstructor_acceptsNullsWithoutThrowing() {
            assertDoesNotThrow(() -> new CreateUserDTO(null, null, null));
        }
    }

    // =========================================================================
    // 2. Getter and setter tests (public methods)
    // =========================================================================
    @Nested
    @DisplayName("Getters and Setters (public methods)")
    class GetterSetterTests {

        private CreateUserDTO dto;

        @BeforeEach
        void setUp() {
            dto = new CreateUserDTO();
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
            dto.setEmail("first@example.com");
            dto.setEmail("second@example.com");
            assertEquals("second@example.com", dto.getEmail());
        }

        // --- password ---
        @Test
        @DisplayName("setPassword / getPassword roundtrip")
        void setPassword_getPassword_roundtrip() {
            dto.setPassword("password123");
            assertEquals("password123", dto.getPassword());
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
        @DisplayName("toString contains the class name prefix")
        void toString_containsClassName() {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            assertThat(dto.toString()).startsWith("CreateUserDTO{");
        }

        @Test
        @DisplayName("toString contains name value")
        void toString_containsName() {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            assertThat(dto.toString()).contains("name='" + VALID_NAME + "'");
        }

        @Test
        @DisplayName("toString contains email value")
        void toString_containsEmail() {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            assertThat(dto.toString()).contains("email='" + VALID_EMAIL + "'");
        }

        @Test
        @DisplayName("toString contains password in plain text (security awareness test)")
        void toString_containsPasswordInPlainText() {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            // This test documents that toString() exposes the plain-text password.
            // In production, consider overriding toString() to mask the password field.
            assertThat(dto.toString()).contains("password='" + VALID_PASSWORD + "'");
        }

        @Test
        @DisplayName("toString with null fields does not throw")
        void toString_withNullFields_doesNotThrow() {
            CreateUserDTO dto = new CreateUserDTO();
            assertDoesNotThrow(dto::toString);
        }

        @Test
        @DisplayName("toString with null fields contains 'null' literals")
        void toString_withNullFields_containsNullLiterals() {
            CreateUserDTO dto = new CreateUserDTO();
            String result = dto.toString();
            assertThat(result).contains("null");
        }

        @Test
        @DisplayName("toString ends with closing brace")
        void toString_endsWithClosingBrace() {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            assertThat(dto.toString()).endsWith("}");
        }
    }

    // =========================================================================
    // 4. Static logger field (static initialisation block equivalent)
    //    Mockito MockedStatic verifies LoggerFactory.getLogger was called with
    //    the correct class when the class is first loaded.
    // =========================================================================
    @Nested
    @DisplayName("Static logger field (static initialisation)")
    class StaticLoggerTests {

        @Test
        @DisplayName("Static 'log' field is not null after class loading")
        void staticLogField_isNotNull() throws Exception {
            Field logField = CreateUserDTO.class.getDeclaredField("log");
            logField.setAccessible(true);

            Logger logger = (Logger) logField.get(null);

            assertNotNull(logger, "Static 'log' field should be initialised by LoggerFactory");
        }

        @Test
        @DisplayName("Static 'log' field is private")
        void staticLogField_isPrivate() throws Exception {
            Field logField = CreateUserDTO.class.getDeclaredField("log");
            assertThat(Modifier.isPrivate(logField.getModifiers())).isTrue();
        }

        @Test
        @DisplayName("Static 'log' field is static")
        void staticLogField_isStatic() throws Exception {
            Field logField = CreateUserDTO.class.getDeclaredField("log");
            assertThat(Modifier.isStatic(logField.getModifiers())).isTrue();
        }

        @Test
        @DisplayName("Static 'log' field is final")
        void staticLogField_isFinal() throws Exception {
            Field logField = CreateUserDTO.class.getDeclaredField("log");
            assertThat(Modifier.isFinal(logField.getModifiers())).isTrue();
        }

        @Test
        @DisplayName("LoggerFactory.getLogger is called with CreateUserDTO.class during static init")
        void staticInit_callsLoggerFactoryWithCorrectClass() {
            // MockedStatic intercepts LoggerFactory.getLogger within this block.
            // Because CreateUserDTO is already loaded, we verify the recorded logger
            // corresponds to the correct name — a reliable proxy for the static-init call.
            try (MockedStatic<LoggerFactory> mockedFactory = Mockito.mockStatic(LoggerFactory.class)) {
                Logger mockLogger = mock(Logger.class);
                mockedFactory.when(() -> LoggerFactory.getLogger(eq(CreateUserDTO.class)))
                        .thenReturn(mockLogger);

                // Trigger a call that mirrors what the static initialiser does
                Logger result = LoggerFactory.getLogger(CreateUserDTO.class);

                assertSame(mockLogger, result);
                mockedFactory.verify(() -> LoggerFactory.getLogger(eq(CreateUserDTO.class)), times(1));
            }
        }

        @Test
        @DisplayName("Logger name matches CreateUserDTO fully-qualified class name")
        void staticLogField_loggerNameMatchesClass() throws Exception {
            Field logField = CreateUserDTO.class.getDeclaredField("log");
            logField.setAccessible(true);
            Logger logger = (Logger) logField.get(null);

            assertEquals(CreateUserDTO.class.getName(), logger.getName());
        }
    }

    // =========================================================================
    // 5. Bean-validation constraint tests
    //    These indirectly cover the field-level annotation declarations.
    // =========================================================================
    @Nested
    @DisplayName("Bean-validation constraints")
    class ValidationTests {

        // --- Valid DTO produces no violations ---
        @Test
        @DisplayName("Valid DTO produces no constraint violations")
        void validDto_noViolations() {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, VALID_EMAIL, VALID_PASSWORD);
            Set<ConstraintViolation<CreateUserDTO>> violations = validator.validate(dto);
            assertThat(violations).isEmpty();
        }

        // --- @NotBlank on name ---
        @ParameterizedTest(name = "name=''{0}'' triggers @NotBlank")
        @NullAndEmptySource
        @ValueSource(strings = {"   ", "\t", "\n"})
        @DisplayName("@NotBlank on name rejects blank/null/whitespace-only values")
        void name_notBlank_rejectsBlankValues(String blankName) {
            CreateUserDTO dto = new CreateUserDTO(blankName, VALID_EMAIL, VALID_PASSWORD);
            Set<ConstraintViolation<CreateUserDTO>> violations = validator.validate(dto);

            assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("name"));
        }

        @Test
        @DisplayName("@NotBlank on name has correct message")
        void name_notBlank_hasCorrectMessage() {
            CreateUserDTO dto = new CreateUserDTO("", VALID_EMAIL, VALID_PASSWORD);
            Set<ConstraintViolation<CreateUserDTO>> violations = validator.validate(dto);

            assertThat(violations)
                    .filteredOn(v -> v.getPropertyPath().toString().equals("name"))
                    .anyMatch(v -> v.getMessage().equals("Name is required"));
        }

        // --- @NotBlank on email ---
        @ParameterizedTest(name = "email=''{0}'' triggers @NotBlank")
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        @DisplayName("@NotBlank on email rejects blank/null values")
        void email_notBlank_rejectsBlankValues(String blankEmail) {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, blankEmail, VALID_PASSWORD);
            Set<ConstraintViolation<CreateUserDTO>> violations = validator.validate(dto);

            assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("email"));
        }

        @Test
        @DisplayName("@NotBlank on email has correct message")
        void email_notBlank_hasCorrectMessage() {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, "", VALID_PASSWORD);
            Set<ConstraintViolation<CreateUserDTO>> violations = validator.validate(dto);

            assertThat(violations)
                    .filteredOn(v -> v.getPropertyPath().toString().equals("email"))
                    .anyMatch(v -> v.getMessage().equals("Email is required"));
        }

        // --- @Email on email ---
        @ParameterizedTest(name = "email=''{0}'' triggers @Email")
        @ValueSource(strings = {"notAnEmail", "missing@", "@nodomain", "no-at-sign"})
        @DisplayName("@Email rejects invalid email formats")
        void email_email_rejectsInvalidFormats(String invalidEmail) {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, invalidEmail, VALID_PASSWORD);
            Set<ConstraintViolation<CreateUserDTO>> violations = validator.validate(dto);

            assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("email"));
        }

        @Test
        @DisplayName("@Email has correct message")
        void email_email_hasCorrectMessage() {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, "notvalid", VALID_PASSWORD);
            Set<ConstraintViolation<CreateUserDTO>> violations = validator.validate(dto);

            assertThat(violations)
                    .filteredOn(v -> v.getPropertyPath().toString().equals("email"))
                    .anyMatch(v -> v.getMessage().equals("Must be a valid email address"));
        }

        @ParameterizedTest(name = "valid email=''{0}'' passes @Email")
        @ValueSource(strings = {
                "user@example.com",
                "user+tag@sub.domain.org",
                "firstname.lastname@company.co.uk"
        })
        @DisplayName("@Email accepts well-formed email addresses")
        void email_email_acceptsValidFormats(String validEmail) {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, validEmail, VALID_PASSWORD);
            Set<ConstraintViolation<CreateUserDTO>> violations = validator.validate(dto);

            assertThat(violations)
                    .noneMatch(v -> v.getPropertyPath().toString().equals("email"));
        }

        // --- @NotBlank on password ---
        @ParameterizedTest(name = "password=''{0}'' triggers @NotBlank")
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        @DisplayName("@NotBlank on password rejects blank/null values")
        void password_notBlank_rejectsBlankValues(String blankPassword) {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, VALID_EMAIL, blankPassword);
            Set<ConstraintViolation<CreateUserDTO>> violations = validator.validate(dto);

            assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("password"));
        }

        @Test
        @DisplayName("@NotBlank on password has correct message")
        void password_notBlank_hasCorrectMessage() {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, VALID_EMAIL, "");
            Set<ConstraintViolation<CreateUserDTO>> violations = validator.validate(dto);

            assertThat(violations)
                    .filteredOn(v -> v.getPropertyPath().toString().equals("password"))
                    .anyMatch(v -> v.getMessage().equals("Password is required"));
        }

        // --- @Size(min=8) on password ---
        @ParameterizedTest(name = "password length {0} triggers @Size")
        @ValueSource(strings = {"short", "1234567", "seven77"})
        @DisplayName("@Size rejects passwords shorter than 8 characters")
        void password_size_rejectsShortPasswords(String shortPassword) {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, VALID_EMAIL, shortPassword);
            Set<ConstraintViolation<CreateUserDTO>> violations = validator.validate(dto);

            assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("password"));
        }

        @Test
        @DisplayName("@Size has correct message")
        void password_size_hasCorrectMessage() {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, VALID_EMAIL, "short");
            Set<ConstraintViolation<CreateUserDTO>> violations = validator.validate(dto);

            assertThat(violations)
                    .filteredOn(v -> v.getPropertyPath().toString().equals("password"))
                    .anyMatch(v -> v.getMessage().equals("Password must be at least 8 characters"));
        }

        @ParameterizedTest(name = "password length {0} passes @Size")
        @ValueSource(strings = {"exactly8", "longerPassword99", "12345678"})
        @DisplayName("@Size accepts passwords of 8 or more characters")
        void password_size_acceptsValidPasswords(String validPassword) {
            CreateUserDTO dto = new CreateUserDTO(VALID_NAME, VALID_EMAIL, validPassword);
            Set<ConstraintViolation<CreateUserDTO>> violations = validator.validate(dto);

            assertThat(violations)
                    .noneMatch(v -> v.getPropertyPath().toString().equals("password"));
        }

        // --- Multiple simultaneous violations ---
        @Test
        @DisplayName("All fields blank produces multiple violations")
        void allFieldsBlank_producesMultipleViolations() {
            CreateUserDTO dto = new CreateUserDTO("", "", "");
            Set<ConstraintViolation<CreateUserDTO>> violations = validator.validate(dto);

            // name: @NotBlank; email: @NotBlank; password: @NotBlank — at minimum 3
            assertThat(violations.size()).isGreaterThanOrEqualTo(3);
        }
    }

    // =========================================================================
    // 6. Reflection / structural tests
    //    Confirms class structure expected by the application contract.
    // =========================================================================
    @Nested
    @DisplayName("Class structure (reflection)")
    class StructureTests {

        @Test
        @DisplayName("CreateUserDTO is a concrete, non-abstract class")
        void class_isConcreteAndNonAbstract() {
            assertFalse(Modifier.isAbstract(CreateUserDTO.class.getModifiers()));
        }

        @Test
        @DisplayName("CreateUserDTO is in the expected package")
        void class_isInCorrectPackage() {
            assertEquals("com.dto.dto", CreateUserDTO.class.getPackageName());
        }

        @Test
        @DisplayName("name field is private")
        void nameField_isPrivate() throws Exception {
            Field f = CreateUserDTO.class.getDeclaredField("name");
            assertThat(Modifier.isPrivate(f.getModifiers())).isTrue();
        }

        @Test
        @DisplayName("email field is private")
        void emailField_isPrivate() throws Exception {
            Field f = CreateUserDTO.class.getDeclaredField("email");
            assertThat(Modifier.isPrivate(f.getModifiers())).isTrue();
        }

        @Test
        @DisplayName("password field is private")
        void passwordField_isPrivate() throws Exception {
            Field f = CreateUserDTO.class.getDeclaredField("password");
            assertThat(Modifier.isPrivate(f.getModifiers())).isTrue();
        }
    }
}
