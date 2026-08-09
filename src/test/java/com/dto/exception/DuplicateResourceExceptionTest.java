package com.dto.exception;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.lang.reflect.Constructor;
import java.lang.reflect.Modifier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link DuplicateResourceException}.
 *
 * Coverage targets:
 *  - Single-arg constructor (message delegation to super)
 *  - getMessage() — inherited from Throwable
 *  - getCause()   — must be null (single-arg constructor)
 *  - Class hierarchy — extends RuntimeException (unchecked)
 *  - @ResponseStatus annotation — HttpStatus.CONFLICT
 *  - throw / catch behaviour
 *  - Structural / reflection assertions
 */
@DisplayName("DuplicateResourceException")
class DuplicateResourceExceptionTest {

    private static final String SAMPLE_MESSAGE = "Email 'alice@example.com' already exists";

    // =========================================================================
    // 1. Constructor tests
    // =========================================================================
    @Nested
    @DisplayName("Constructor")
    class ConstructorTests {

        @Test
        @DisplayName("Constructor sets message correctly via super(message)")
        void constructor_setsMessageCorrectly() {
            DuplicateResourceException ex = new DuplicateResourceException(SAMPLE_MESSAGE);
            assertEquals(SAMPLE_MESSAGE, ex.getMessage());
        }

        @ParameterizedTest(name = "message=''{0}'' is stored as-is")
        @ValueSource(strings = {
            "Duplicate entry",
            "User with email 'x@y.com' already exists",
            "  leading and trailing spaces  ",
            "特殊文字メッセージ"
        })
        @DisplayName("Constructor stores any non-null message string as-is")
        void constructor_storesAnyStringMessageAsIs(String message) {
            DuplicateResourceException ex = new DuplicateResourceException(message);
            assertEquals(message, ex.getMessage());
        }

        @ParameterizedTest(name = "message=''{0}'' — null/empty accepted without throwing")
        @NullAndEmptySource
        @DisplayName("Constructor accepts null and empty message without throwing")
        void constructor_acceptsNullAndEmptyMessage(String message) {
            assertDoesNotThrow(() -> new DuplicateResourceException(message));
        }

        @Test
        @DisplayName("Constructor with null message stores null (getMessage() returns null)")
        void constructor_nullMessage_getMessageReturnsNull() {
            DuplicateResourceException ex = new DuplicateResourceException(null);
            assertNull(ex.getMessage());
        }

        @Test
        @DisplayName("Constructor with empty message stores empty string")
        void constructor_emptyMessage_getMessageReturnsEmptyString() {
            DuplicateResourceException ex = new DuplicateResourceException("");
            assertEquals("", ex.getMessage());
        }

        @Test
        @DisplayName("Class declares exactly one constructor")
        void class_declaresExactlyOneConstructor() {
            assertEquals(1, DuplicateResourceException.class.getDeclaredConstructors().length);
        }

        @Test
        @DisplayName("Single constructor takes exactly one String parameter")
        void constructor_takesSingleStringParameter() throws Exception {
            Constructor<DuplicateResourceException> ctor =
                DuplicateResourceException.class.getDeclaredConstructor(String.class);
            assertNotNull(ctor);
        }

        @Test
        @DisplayName("Constructor is public")
        void constructor_isPublic() throws Exception {
            Constructor<DuplicateResourceException> ctor =
                DuplicateResourceException.class.getDeclaredConstructor(String.class);
            assertThat(Modifier.isPublic(ctor.getModifiers())).isTrue();
        }
    }

    // =========================================================================
    // 2. Inherited Throwable / Exception behaviour
    // =========================================================================
    @Nested
    @DisplayName("Inherited Throwable behaviour")
    class ThrowableBehaviourTests {

        @Test
        @DisplayName("getCause() returns null — single-arg constructor does not set a cause")
        void getCause_returnsNull() {
            DuplicateResourceException ex = new DuplicateResourceException(SAMPLE_MESSAGE);
            assertNull(ex.getCause());
        }

        @Test
        @DisplayName("getMessage() returns the exact string passed to the constructor")
        void getMessage_returnsConstructorArgument() {
            String message = "resource already exists";
            DuplicateResourceException ex = new DuplicateResourceException(message);
            assertSame(message, ex.getMessage());
        }

        @Test
        @DisplayName("getLocalizedMessage() returns the same value as getMessage()")
        void getLocalizedMessage_matchesGetMessage() {
            DuplicateResourceException ex = new DuplicateResourceException(SAMPLE_MESSAGE);
            assertEquals(ex.getMessage(), ex.getLocalizedMessage());
        }

        @Test
        @DisplayName("toString() contains the class name and message")
        void toString_containsClassNameAndMessage() {
            DuplicateResourceException ex = new DuplicateResourceException(SAMPLE_MESSAGE);
            String result = ex.toString();
            assertThat(result)
                .contains("DuplicateResourceException")
                .contains(SAMPLE_MESSAGE);
        }

        @Test
        @DisplayName("getStackTrace() is non-null and non-empty after construction")
        void getStackTrace_isNonNullAndNonEmpty() {
            DuplicateResourceException ex = new DuplicateResourceException(SAMPLE_MESSAGE);
            assertThat(ex.getStackTrace()).isNotNull().isNotEmpty();
        }

        @Test
        @DisplayName("getSuppressed() returns empty array — no suppressed exceptions added")
        void getSuppressed_returnsEmptyArray() {
            DuplicateResourceException ex = new DuplicateResourceException(SAMPLE_MESSAGE);
            assertThat(ex.getSuppressed()).isEmpty();
        }
    }

    // =========================================================================
    // 3. Class hierarchy — unchecked exception chain
    // =========================================================================
    @Nested
    @DisplayName("Class hierarchy")
    class HierarchyTests {

        @Test
        @DisplayName("DuplicateResourceException extends RuntimeException directly")
        void class_extendsRuntimeException() {
            assertEquals(
                RuntimeException.class,
                DuplicateResourceException.class.getSuperclass()
            );
        }

        @Test
        @DisplayName("DuplicateResourceException is an instance of RuntimeException")
        void instance_isInstanceOfRuntimeException() {
            DuplicateResourceException ex = new DuplicateResourceException(SAMPLE_MESSAGE);
            assertThat(ex).isInstanceOf(RuntimeException.class);
        }

        @Test
        @DisplayName("DuplicateResourceException is an instance of Exception")
        void instance_isInstanceOfException() {
            DuplicateResourceException ex = new DuplicateResourceException(SAMPLE_MESSAGE);
            assertThat(ex).isInstanceOf(Exception.class);
        }

        @Test
        @DisplayName("DuplicateResourceException is an instance of Throwable")
        void instance_isInstanceOfThrowable() {
            DuplicateResourceException ex = new DuplicateResourceException(SAMPLE_MESSAGE);
            assertThat(ex).isInstanceOf(Throwable.class);
        }

        @Test
        @DisplayName("DuplicateResourceException is NOT a checked exception")
        void class_isNotCheckedException() {
            // Checked exceptions must extend Exception but NOT RuntimeException.
            // Since DuplicateResourceException extends RuntimeException it is unchecked.
            assertFalse(
                Exception.class.isAssignableFrom(DuplicateResourceException.class)
                && !RuntimeException.class.isAssignableFrom(DuplicateResourceException.class)
            );
        }
    }

    // =========================================================================
    // 4. throw / catch behaviour
    // =========================================================================
    @Nested
    @DisplayName("throw / catch behaviour")
    class ThrowCatchTests {

        @Test
        @DisplayName("Can be thrown and caught as DuplicateResourceException")
        void canBeThrownAndCaughtAsItself() {
            assertThatThrownBy(() -> { throw new DuplicateResourceException(SAMPLE_MESSAGE); })
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage(SAMPLE_MESSAGE);
        }

        @Test
        @DisplayName("Can be caught as RuntimeException (unchecked)")
        void canBeCaughtAsRuntimeException() {
            assertThatThrownBy(() -> { throw new DuplicateResourceException(SAMPLE_MESSAGE); })
                .isInstanceOf(RuntimeException.class);
        }

        @Test
        @DisplayName("Can be caught as Exception")
        void canBeCaughtAsException() {
            assertThatThrownBy(() -> { throw new DuplicateResourceException(SAMPLE_MESSAGE); })
                .isInstanceOf(Exception.class);
        }

        @Test
        @DisplayName("Message is preserved through a throw / catch cycle")
        void message_isPreservedThroughThrowCatch() {
            String message = "conflict: duplicate resource";
            try {
                throw new DuplicateResourceException(message);
            } catch (DuplicateResourceException ex) {
                assertEquals(message, ex.getMessage());
            }
        }

        @Test
        @DisplayName("Does NOT require a checked-exception declaration on the calling method")
        void doesNotRequireCheckedExceptionDeclaration() {
            // This test compiles and runs without a 'throws' clause — confirming it is unchecked.
            Runnable thrower = () -> { throw new DuplicateResourceException(SAMPLE_MESSAGE); };
            assertThatThrownBy(thrower::run).isInstanceOf(DuplicateResourceException.class);
        }
    }

    // =========================================================================
    // 5. @ResponseStatus annotation — HttpStatus.CONFLICT
    // =========================================================================
    @Nested
    @DisplayName("@ResponseStatus annotation")
    class ResponseStatusAnnotationTests {

        @Test
        @DisplayName("Class is annotated with @ResponseStatus")
        void class_hasResponseStatusAnnotation() {
            assertNotNull(
                DuplicateResourceException.class.getAnnotation(ResponseStatus.class),
                "DuplicateResourceException must be annotated with @ResponseStatus"
            );
        }

        @Test
        @DisplayName("@ResponseStatus value is HttpStatus.CONFLICT (409)")
        void responseStatus_valueIsConflict() {
            ResponseStatus annotation =
                DuplicateResourceException.class.getAnnotation(ResponseStatus.class);
            assertEquals(HttpStatus.CONFLICT, annotation.value());
        }

        @Test
        @DisplayName("@ResponseStatus HTTP status code is 409")
        void responseStatus_httpStatusCodeIs409() {
            ResponseStatus annotation =
                DuplicateResourceException.class.getAnnotation(ResponseStatus.class);
            assertEquals(409, annotation.value().value());
        }

        @Test
        @DisplayName("@ResponseStatus is NOT HttpStatus.NOT_FOUND — correct status confirmed")
        void responseStatus_isNotNotFound() {
            ResponseStatus annotation =
                DuplicateResourceException.class.getAnnotation(ResponseStatus.class);
            assertNotEquals(HttpStatus.NOT_FOUND, annotation.value());
        }
    }

    // =========================================================================
    // 6. Structural / reflection tests
    // =========================================================================
    @Nested
    @DisplayName("Class structure (reflection)")
    class StructureTests {

        @Test
        @DisplayName("Class is public")
        void class_isPublic() {
            assertThat(Modifier.isPublic(DuplicateResourceException.class.getModifiers())).isTrue();
        }

        @Test
        @DisplayName("Class is concrete and non-abstract")
        void class_isConcreteAndNonAbstract() {
            assertFalse(Modifier.isAbstract(DuplicateResourceException.class.getModifiers()));
        }

        @Test
        @DisplayName("Class is in the expected package")
        void class_isInCorrectPackage() {
            assertEquals("com.dto.exception", DuplicateResourceException.class.getPackageName());
        }

        @Test
        @DisplayName("Class declares no instance fields of its own")
        void class_declaresNoInstanceFields() {
            long ownInstanceFields = java.util.Arrays.stream(
                    DuplicateResourceException.class.getDeclaredFields())
                .filter(f -> !Modifier.isStatic(f.getModifiers()))
                .count();
            assertEquals(0, ownInstanceFields,
                "DuplicateResourceException should declare no instance fields");
        }

        @Test
        @DisplayName("Class declares no additional non-synthetic methods beyond the constructor")
        void class_declaresNoAdditionalMethods() {
            // getDeclaredMethods() includes compiler-generated synthetic/bridge methods
            // (e.g. covariant return bridges added by javac for Serializable subtypes on JDK 17+).
            // We filter those out — only source-level declared methods count.
            long nonSyntheticMethods = java.util.Arrays.stream(
                    DuplicateResourceException.class.getDeclaredMethods())
                .filter(m -> !m.isSynthetic() && !m.isBridge())
                .count();
            assertEquals(0, nonSyntheticMethods,
                "DuplicateResourceException should declare no non-synthetic methods of its own");
        }
    }
}
