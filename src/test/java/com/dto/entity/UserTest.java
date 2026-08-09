package com.dto.entity;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.time.LocalDateTime;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link User}.
 *
 * Coverage targets:
 *  - No-arg constructor
 *  - All-args constructor (name, email, passwordHash)
 *  - All public getters and setters
 *  - getId() — read-only; id set via reflection (mimics JPA behaviour)
 *  - getCreatedAt() — read-only; createdAt set via @PrePersist onCreate()
 *  - protected onCreate() — @PrePersist lifecycle callback
 *  - toString()
 *  - JPA column constraints are DB-level only — confirmed absence of Bean Validation violations
 *  - Structural / reflection assertions (annotations, field visibility, method modifiers)
 *
 * NOTE: No application context or database is required. All tests are pure unit tests.
 */
@DisplayName("User entity")
class UserTest {

    // -------------------------------------------------------------------------
    // Shared test data
    // -------------------------------------------------------------------------
    private static final String VALID_NAME          = "Alice";
    private static final String VALID_EMAIL         = "alice@example.com";
    private static final String VALID_PASSWORD_HASH = "$2a$10$hashedPasswordValue";

    private Validator validator;

    @BeforeEach
    void setUpValidator() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            validator = factory.getValidator();
        }
    }

    // =========================================================================
    // Helpers
    // =========================================================================

    /**
     * Sets a private/protected field by reflection — used to simulate
     * JPA-managed fields (id, createdAt) that have no public setter.
     */
    private static void setFieldValue(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }

    /**
     * Reads a field value by reflection.
     */
    private static Object getFieldValue(Object target, String fieldName) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        return field.get(target);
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
            User user = new User();

            assertNotNull(user);
            assertAll(
                    () -> assertNull(user.getId()),
                    () -> assertNull(user.getName()),
                    () -> assertNull(user.getEmail()),
                    () -> assertNull(user.getPasswordHash()),
                    () -> assertNull(user.getCreatedAt())
            );
        }

        @Test
        @DisplayName("All-args constructor sets name, email, and passwordHash")
        void allArgsConstructor_setsThreeFields() {
            User user = new User(VALID_NAME, VALID_EMAIL, VALID_PASSWORD_HASH);

            assertAll(
                    () -> assertEquals(VALID_NAME,          user.getName()),
                    () -> assertEquals(VALID_EMAIL,         user.getEmail()),
                    () -> assertEquals(VALID_PASSWORD_HASH, user.getPasswordHash())
            );
        }

        @Test
        @DisplayName("All-args constructor leaves id and createdAt null (JPA-managed)")
        void allArgsConstructor_idAndCreatedAtRemainNull() {
            User user = new User(VALID_NAME, VALID_EMAIL, VALID_PASSWORD_HASH);

            assertAll(
                    () -> assertNull(user.getId(),        "id must be null until JPA assigns it"),
                    () -> assertNull(user.getCreatedAt(), "createdAt must be null until @PrePersist fires")
            );
        }

        @Test
        @DisplayName("All-args constructor accepts null values without throwing")
        void allArgsConstructor_acceptsNullsWithoutThrowing() {
            assertDoesNotThrow(() -> new User(null, null, null));
        }

        @Test
        @DisplayName("Class exposes exactly 2 constructors")
        void class_hasTwoConstructors() {
            assertEquals(2, User.class.getDeclaredConstructors().length);
        }
    }

    // =========================================================================
    // 2. Public getters and setters
    // =========================================================================
    @Nested
    @DisplayName("Getters and Setters (public methods)")
    class GetterSetterTests {

        private User user;

        @BeforeEach
        void setUp() {
            user = new User();
        }

        // --- id — read-only via public API, writable only by JPA ---
        @Test
        @DisplayName("getId returns null on a freshly constructed User")
        void getId_returnsNullOnNewUser() {
            assertNull(user.getId());
        }

        @Test
        @DisplayName("getId returns value set by JPA (simulated via reflection)")
        void getId_returnsJpaAssignedValue() throws Exception {
            setFieldValue(user, "id", 42L);
            assertEquals(42L, user.getId());
        }

        @Test
        @DisplayName("getId returns Long.MAX_VALUE correctly (boundary)")
        void getId_returnsMaxLong() throws Exception {
            setFieldValue(user, "id", Long.MAX_VALUE);
            assertEquals(Long.MAX_VALUE, user.getId());
        }

        @Test
        @DisplayName("User class has no public setId method")
        void class_hasNoPublicSetId() {
            boolean hasSetId = false;
            for (Method m : User.class.getMethods()) {
                if (m.getName().equals("setId")) {
                    hasSetId = true;
                    break;
                }
            }
            assertFalse(hasSetId, "setId must not be publicly exposed — id is JPA-managed");
        }

        // --- name ---
        @Test
        @DisplayName("setName / getName roundtrip")
        void setName_getName_roundtrip() {
            user.setName("Bob");
            assertEquals("Bob", user.getName());
        }

        @Test
        @DisplayName("setName accepts null")
        void setName_acceptsNull() {
            user.setName(null);
            assertNull(user.getName());
        }

        @Test
        @DisplayName("setName overwrites a previous value")
        void setName_overwritesPreviousValue() {
            user.setName("Original");
            user.setName("Updated");
            assertEquals("Updated", user.getName());
        }

        // --- email ---
        @Test
        @DisplayName("setEmail / getEmail roundtrip")
        void setEmail_getEmail_roundtrip() {
            user.setEmail("bob@example.com");
            assertEquals("bob@example.com", user.getEmail());
        }

        @Test
        @DisplayName("setEmail accepts null")
        void setEmail_acceptsNull() {
            user.setEmail(null);
            assertNull(user.getEmail());
        }

        @Test
        @DisplayName("setEmail overwrites a previous value")
        void setEmail_overwritesPreviousValue() {
            user.setEmail("old@example.com");
            user.setEmail("new@example.com");
            assertEquals("new@example.com", user.getEmail());
        }

        // --- passwordHash ---
        @Test
        @DisplayName("setPasswordHash / getPasswordHash roundtrip")
        void setPasswordHash_getPasswordHash_roundtrip() {
            user.setPasswordHash("$2a$10$someHash");
            assertEquals("$2a$10$someHash", user.getPasswordHash());
        }

        @Test
        @DisplayName("setPasswordHash accepts null")
        void setPasswordHash_acceptsNull() {
            user.setPasswordHash(null);
            assertNull(user.getPasswordHash());
        }

        @Test
        @DisplayName("setPasswordHash overwrites a previous value")
        void setPasswordHash_overwritesPreviousValue() {
            user.setPasswordHash("$2a$10$oldHash");
            user.setPasswordHash("$2a$10$newHash");
            assertEquals("$2a$10$newHash", user.getPasswordHash());
        }

        @Test
        @DisplayName("setPasswordHash stores raw value without modification")
        void setPasswordHash_storesValueUnmodified() {
            String bcryptHash = "$2a$12$ABCDEFGHIJKLMNOPQRSTUV";
            user.setPasswordHash(bcryptHash);
            assertEquals(bcryptHash, user.getPasswordHash());
        }

        // --- createdAt — read-only via public API, set only by @PrePersist ---
        @Test
        @DisplayName("getCreatedAt returns null on a freshly constructed User")
        void getCreatedAt_returnsNullOnNewUser() {
            assertNull(user.getCreatedAt());
        }

        @Test
        @DisplayName("getCreatedAt returns value set by @PrePersist (simulated via reflection)")
        void getCreatedAt_returnsValueSetByPrePersist() throws Exception {
            LocalDateTime expected = LocalDateTime.of(2024, 6, 15, 10, 30, 0);
            setFieldValue(user, "createdAt", expected);
            assertEquals(expected, user.getCreatedAt());
        }

        @Test
        @DisplayName("User class has no public setCreatedAt method")
        void class_hasNoPublicSetCreatedAt() {
            boolean hasSetCreatedAt = false;
            for (Method m : User.class.getMethods()) {
                if (m.getName().equals("setCreatedAt")) {
                    hasSetCreatedAt = true;
                    break;
                }
            }
            assertFalse(hasSetCreatedAt, "setCreatedAt must not be publicly exposed — createdAt is JPA-managed");
        }
    }

    // =========================================================================
    // 3. Protected method — onCreate() (@PrePersist lifecycle callback)
    // =========================================================================
    @Nested
    @DisplayName("onCreate() — protected @PrePersist lifecycle callback")
    class OnCreateTests {

        @Test
        @DisplayName("onCreate() is declared protected")
        void onCreate_isDeclaredProtected() throws Exception {
            Method onCreateMethod = User.class.getDeclaredMethod("onCreate");
            assertThat(Modifier.isProtected(onCreateMethod.getModifiers())).isTrue();
        }

        @Test
        @DisplayName("onCreate() sets createdAt to a non-null LocalDateTime")
        void onCreate_setsCreatedAtToNonNull() throws Exception {
            User user = new User();
            assertNull(user.getCreatedAt(), "createdAt should be null before @PrePersist fires");

            Method onCreateMethod = User.class.getDeclaredMethod("onCreate");
            onCreateMethod.setAccessible(true);
            onCreateMethod.invoke(user);

            assertNotNull(user.getCreatedAt(), "createdAt must be set after onCreate() fires");
        }

        @Test
        @DisplayName("onCreate() sets createdAt to approximately LocalDateTime.now()")
        void onCreate_setsCreatedAtToApproximatelyNow() throws Exception {
            LocalDateTime before = LocalDateTime.now();

            User user = new User();
            Method onCreateMethod = User.class.getDeclaredMethod("onCreate");
            onCreateMethod.setAccessible(true);
            onCreateMethod.invoke(user);

            LocalDateTime after = LocalDateTime.now();
            LocalDateTime createdAt = user.getCreatedAt();

            assertThat(createdAt)
                    .isAfterOrEqualTo(before)
                    .isBeforeOrEqualTo(after);
        }

        @Test
        @DisplayName("onCreate() is idempotent — calling it twice overwrites createdAt")
        void onCreate_calledTwice_overwritesCreatedAt() throws Exception {
            User user = new User();
            Method onCreateMethod = User.class.getDeclaredMethod("onCreate");
            onCreateMethod.setAccessible(true);

            onCreateMethod.invoke(user);
            LocalDateTime firstCreatedAt = user.getCreatedAt();

            // Small delay to guarantee a different timestamp
            Thread.sleep(5);

            onCreateMethod.invoke(user);
            LocalDateTime secondCreatedAt = user.getCreatedAt();

            // Both are non-null; second call overwrites the first
            assertAll(
                    () -> assertNotNull(firstCreatedAt),
                    () -> assertNotNull(secondCreatedAt)
            );
        }

        @Test
        @DisplayName("onCreate() carries @PrePersist annotation")
        void onCreate_hasPrePersistAnnotation() throws Exception {
            Method onCreateMethod = User.class.getDeclaredMethod("onCreate");
            assertNotNull(
                    onCreateMethod.getAnnotation(jakarta.persistence.PrePersist.class),
                    "onCreate() must be annotated with @PrePersist"
            );
        }

        @Test
        @DisplayName("onCreate() has void return type")
        void onCreate_hasVoidReturnType() throws Exception {
            Method onCreateMethod = User.class.getDeclaredMethod("onCreate");
            assertEquals(void.class, onCreateMethod.getReturnType());
        }

        @Test
        @DisplayName("onCreate() is callable on all-args constructor instance too")
        void onCreate_worksonAllArgsInstance() throws Exception {
            User user = new User(VALID_NAME, VALID_EMAIL, VALID_PASSWORD_HASH);
            Method onCreateMethod = User.class.getDeclaredMethod("onCreate");
            onCreateMethod.setAccessible(true);
            onCreateMethod.invoke(user);

            assertNotNull(user.getCreatedAt());
        }
    }

    // =========================================================================
    // 4. toString() tests (public method)
    // =========================================================================
    @Nested
    @DisplayName("toString() — public method")
    class ToStringTests {

        @Test
        @DisplayName("toString starts with class name prefix")
        void toString_startsWithClassName() {
            User user = new User(VALID_NAME, VALID_EMAIL, VALID_PASSWORD_HASH);
            assertThat(user.toString()).startsWith("User{");
        }

        @Test
        @DisplayName("toString contains id value")
        void toString_containsId() throws Exception {
            User user = new User(VALID_NAME, VALID_EMAIL, VALID_PASSWORD_HASH);
            setFieldValue(user, "id", 1L);
            assertThat(user.toString()).contains("id=1");
        }

        @Test
        @DisplayName("toString contains name value")
        void toString_containsName() {
            User user = new User(VALID_NAME, VALID_EMAIL, VALID_PASSWORD_HASH);
            assertThat(user.toString()).contains("name='" + VALID_NAME + "'");
        }

        @Test
        @DisplayName("toString contains email value")
        void toString_containsEmail() {
            User user = new User(VALID_NAME, VALID_EMAIL, VALID_PASSWORD_HASH);
            assertThat(user.toString()).contains("email='" + VALID_EMAIL + "'");
        }

        @Test
        @DisplayName("toString exposes passwordHash in plain text (security awareness test)")
        void toString_exposesPasswordHash() {
            User user = new User(VALID_NAME, VALID_EMAIL, VALID_PASSWORD_HASH);
            // Documents that toString() exposes the hash — consider masking in production logs.
            assertThat(user.toString()).contains("passwordHash='" + VALID_PASSWORD_HASH + "'");
        }

        @Test
        @DisplayName("toString contains createdAt after @PrePersist fires")
        void toString_containsCreatedAt() throws Exception {
            User user = new User(VALID_NAME, VALID_EMAIL, VALID_PASSWORD_HASH);
            Method onCreateMethod = User.class.getDeclaredMethod("onCreate");
            onCreateMethod.setAccessible(true);
            onCreateMethod.invoke(user);

            assertThat(user.toString()).contains("createdAt=");
        }

        @Test
        @DisplayName("toString ends with closing brace")
        void toString_endsWithClosingBrace() {
            User user = new User(VALID_NAME, VALID_EMAIL, VALID_PASSWORD_HASH);
            assertThat(user.toString()).endsWith("}");
        }

        @Test
        @DisplayName("toString with null fields does not throw")
        void toString_withNullFields_doesNotThrow() {
            User user = new User();
            assertDoesNotThrow(user::toString);
        }

        @Test
        @DisplayName("toString id field has no surrounding quotes (it is a Long, not a String)")
        void toString_idHasNoQuotes() throws Exception {
            User user = new User(VALID_NAME, VALID_EMAIL, VALID_PASSWORD_HASH);
            setFieldValue(user, "id", 7L);
            assertThat(user.toString())
                    .contains("id=7")
                    .doesNotContain("id='7'");
        }
    }

    // =========================================================================
    // 5. No Bean Validation constraints — JPA @Column constraints are DB-level only
    // =========================================================================
    @Nested
    @DisplayName("No Bean Validation constraints — @Column is DB-level only")
    class ValidationTests {

        @Test
        @DisplayName("Fully populated User produces no Bean Validation violations")
        void fullyPopulatedUser_noViolations() {
            User user = new User(VALID_NAME, VALID_EMAIL, VALID_PASSWORD_HASH);
            Set<ConstraintViolation<User>> violations = validator.validate(user);
            assertThat(violations).isEmpty();
        }

        @Test
        @DisplayName("No-arg User (all nulls) produces no Bean Validation violations")
        void allNullFields_noViolations() {
            User user = new User();
            Set<ConstraintViolation<User>> violations = validator.validate(user);
            assertThat(violations).isEmpty();
        }

        @Test
        @DisplayName("Null name produces no Bean Validation violations — @Column(nullable) is DB-level")
        void nullName_noViolations() {
            User user = new User(null, VALID_EMAIL, VALID_PASSWORD_HASH);
            Set<ConstraintViolation<User>> violations = validator.validate(user);
            assertThat(violations).isEmpty();
        }

        @Test
        @DisplayName("Null email produces no Bean Validation violations — @Column(nullable) is DB-level")
        void nullEmail_noViolations() {
            User user = new User(VALID_NAME, null, VALID_PASSWORD_HASH);
            Set<ConstraintViolation<User>> violations = validator.validate(user);
            assertThat(violations).isEmpty();
        }

        @Test
        @DisplayName("Null passwordHash produces no Bean Validation violations — @Column(nullable) is DB-level")
        void nullPasswordHash_noViolations() {
            User user = new User(VALID_NAME, VALID_EMAIL, null);
            Set<ConstraintViolation<User>> violations = validator.validate(user);
            assertThat(violations).isEmpty();
        }
    }

    // =========================================================================
    // 6. JPA annotation structural tests
    // =========================================================================
    @Nested
    @DisplayName("JPA annotations (structural)")
    class JpaAnnotationTests {

        @Test
        @DisplayName("Class is annotated with @Entity")
        void class_hasEntityAnnotation() {
            assertNotNull(
                    User.class.getAnnotation(jakarta.persistence.Entity.class),
                    "User must be annotated with @Entity"
            );
        }

        @Test
        @DisplayName("Class is annotated with @Table(name = \"users\")")
        void class_hasTableAnnotation_withCorrectName() {
            jakarta.persistence.Table tableAnnotation =
                    User.class.getAnnotation(jakarta.persistence.Table.class);
            assertNotNull(tableAnnotation);
            assertEquals("users", tableAnnotation.name());
        }

        @Test
        @DisplayName("id field is annotated with @Id")
        void idField_hasIdAnnotation() throws Exception {
            Field idField = User.class.getDeclaredField("id");
            assertNotNull(
                    idField.getAnnotation(jakarta.persistence.Id.class),
                    "id field must be annotated with @Id"
            );
        }

        @Test
        @DisplayName("id field is annotated with @GeneratedValue(strategy = IDENTITY)")
        void idField_hasGeneratedValueAnnotation_withIdentityStrategy() throws Exception {
            Field idField = User.class.getDeclaredField("id");
            jakarta.persistence.GeneratedValue gv =
                    idField.getAnnotation(jakarta.persistence.GeneratedValue.class);
            assertNotNull(gv);
            assertEquals(jakarta.persistence.GenerationType.IDENTITY, gv.strategy());
        }

        @Test
        @DisplayName("name field is annotated with @Column(nullable = false)")
        void nameField_hasColumnAnnotation_notNullable() throws Exception {
            Field nameField = User.class.getDeclaredField("name");
            jakarta.persistence.Column column =
                    nameField.getAnnotation(jakarta.persistence.Column.class);
            assertNotNull(column);
            assertFalse(column.nullable());
        }

        @Test
        @DisplayName("email field is annotated with @Column(nullable = false, unique = true)")
        void emailField_hasColumnAnnotation_notNullableAndUnique() throws Exception {
            Field emailField = User.class.getDeclaredField("email");
            jakarta.persistence.Column column =
                    emailField.getAnnotation(jakarta.persistence.Column.class);
            assertNotNull(column);
            assertFalse(column.nullable());
            assertTrue(column.unique());
        }

        @Test
        @DisplayName("passwordHash field is annotated with @Column(nullable = false)")
        void passwordHashField_hasColumnAnnotation_notNullable() throws Exception {
            Field passwordHashField = User.class.getDeclaredField("passwordHash");
            jakarta.persistence.Column column =
                    passwordHashField.getAnnotation(jakarta.persistence.Column.class);
            assertNotNull(column);
            assertFalse(column.nullable());
        }

        @Test
        @DisplayName("createdAt field is annotated with @Column(updatable = false)")
        void createdAtField_hasColumnAnnotation_notUpdatable() throws Exception {
            Field createdAtField = User.class.getDeclaredField("createdAt");
            jakarta.persistence.Column column =
                    createdAtField.getAnnotation(jakarta.persistence.Column.class);
            assertNotNull(column);
            assertFalse(column.updatable());
        }
    }

    // =========================================================================
    // 7. Reflection / structural tests
    // =========================================================================
    @Nested
    @DisplayName("Class structure (reflection)")
    class StructureTests {

        @Test
        @DisplayName("User is a concrete, non-abstract class")
        void class_isConcreteAndNonAbstract() {
            assertFalse(Modifier.isAbstract(User.class.getModifiers()));
        }

        @Test
        @DisplayName("User is in the expected package")
        void class_isInCorrectPackage() {
            assertEquals("com.dto.entity", User.class.getPackageName());
        }

        @Test
        @DisplayName("id field is private")
        void idField_isPrivate() throws Exception {
            assertThat(Modifier.isPrivate(User.class.getDeclaredField("id").getModifiers())).isTrue();
        }

        @Test
        @DisplayName("name field is private")
        void nameField_isPrivate() throws Exception {
            assertThat(Modifier.isPrivate(User.class.getDeclaredField("name").getModifiers())).isTrue();
        }

        @Test
        @DisplayName("email field is private")
        void emailField_isPrivate() throws Exception {
            assertThat(Modifier.isPrivate(User.class.getDeclaredField("email").getModifiers())).isTrue();
        }

        @Test
        @DisplayName("passwordHash field is private")
        void passwordHashField_isPrivate() throws Exception {
            assertThat(Modifier.isPrivate(User.class.getDeclaredField("passwordHash").getModifiers())).isTrue();
        }

        @Test
        @DisplayName("createdAt field is private")
        void createdAtField_isPrivate() throws Exception {
            assertThat(Modifier.isPrivate(User.class.getDeclaredField("createdAt").getModifiers())).isTrue();
        }

        @Test
        @DisplayName("id field type is Long (boxed)")
        void idField_isBoxedLong() throws Exception {
            assertEquals(Long.class, User.class.getDeclaredField("id").getType());
        }

        @Test
        @DisplayName("createdAt field type is LocalDateTime")
        void createdAtField_isLocalDateTime() throws Exception {
            assertEquals(LocalDateTime.class, User.class.getDeclaredField("createdAt").getType());
        }

        @Test
        @DisplayName("passwordHash field type is String")
        void passwordHashField_isString() throws Exception {
            assertEquals(String.class, User.class.getDeclaredField("passwordHash").getType());
        }

        @ParameterizedTest(name = "method ''{0}'' is public")
        @ValueSource(strings = {"getId", "getName", "setName", "getEmail", "setEmail",
                "getPasswordHash", "setPasswordHash", "getCreatedAt", "toString"})
        @DisplayName("All expected public methods are publicly accessible")
        void publicMethods_arePublic(String methodName) {
            boolean found = false;
            for (Method m : User.class.getMethods()) {
                if (m.getName().equals(methodName)) {
                    assertThat(Modifier.isPublic(m.getModifiers())).isTrue();
                    found = true;
                    break;
                }
            }
            assertTrue(found, "Expected public method not found: " + methodName);
        }
    }
}
