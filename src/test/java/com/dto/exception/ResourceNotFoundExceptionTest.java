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
 * Unit tests for {@link ResourceNotFoundException}.
 *
 * Coverage targets:
 *  - Single-arg constructor (message delegation to super)
 *  - getMessage() — inherited from Throwable
 *  - getCause()   — must be null (single-arg constructor)
 *  - Class hierarchy — extends RuntimeException (unchecked)
 *  - @ResponseStatus annotation — HttpStatus.NOT_FOUND
 *  - throw / catch behaviour
 *  - Structural / reflection assertions
 */
@DisplayName("ResourceNotFoundException")
class ResourceNotFoundExceptionTest {

    private static final String SAMPLE_MESSAGE = "User with id '99' was not found";

    // =========================================================================
    // 1. Constructor tests
    // =========================================================================
    @Nested
    @DisplayName("Constructor")
    class ConstructorTests {

        @Test
        @DisplayName("Constructor sets message correctly via super(message)")
        void constructor_setsMessageCorrectly() {
            ResourceNotFoundException ex = new ResourceNotFoundException(SAMPLE_MESSAGE);
            assertEquals(SAMPLE_MESSAGE, ex.getMessage());
        }

        @ParameterizedTest(name = "message=''{0}'' is stored as-is")
        @ValueSource(strings = {
            "Resource not found",
            "User with id '42' does not exist",
            "  leading and trailing spaces  ",
            "特殊文字メッセージ"
        })
        @DisplayName("Constructor stores any non-null message string as-is")
        void constructor_storesAnyStringMessageAsIs(String message) {
            ResourceNotFoundException ex = new ResourceNotFoundException(message);
            assertEquals(message, ex.getMessage());
        }

        @ParameterizedTest(name = "message=''{0}'' — null/empty accepted without throwing")
        @NullAndEmptySource
        @DisplayName("Constructor accepts null and empty message without throwing")
        void constructor_acceptsNullAndEmptyMessage(String message) {
            assertDoesNotThrow(() -> new ResourceNotFoundException(message));
        }

        @Test
        @DisplayName("Constructor with null message stores null (getMessage() returns null)")
        void constructor_nullMessage_getMessageReturnsNull() {
            ResourceNotFoundException ex = new ResourceNotFoundException(null);
            assertNull(ex.getMessage());
        }

        @Test
        @DisplayName("Constructor with empty message stores empty string")
        void constructor_emptyMessage_getMessageReturnsEmptyString() {
            ResourceNotFoundException ex = new ResourceNotFoundException("");
            assertEquals("", ex.getMessage());
        }

        @Test
        @DisplayName("Class declares exactly one constructor")
        void class_declaresExactlyOneConstructor() {
            assertEquals(1, ResourceNotFoundException.class.getDeclaredConstructors().length);
        }

        @Test
        @DisplayName("Single constructor takes exactly one String parameter")
        void constructor_takesSingleStringParameter() throws Exception {
            Constructor<ResourceNotFoundException> ctor =
                ResourceNotFoundException.class.getDeclaredConstructor(String.class);
            assertNotNull(ctor);
        }

        @Test
        @DisplayName("Constructor is public")
        void constructor_isPublic() throws Exception {
            Constructor<ResourceNotFoundException> ctor =
                ResourceNotFoundException.class.getDeclaredConstructor(String.class);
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
            ResourceNotFoundException ex = new ResourceNotFoundException(SAMPLE_MESSAGE);
            assertNull(ex.getCause());
        }

        @Test
        @DisplayName("getMessage() returns the exact string passed to the constructor")
        void getMessage_returnsConstructorArgument() {
            String message = "entity not found";
            ResourceNotFoundException ex = new ResourceNotFoundException(message);
            assertSame(message, ex.getMessage());
        }

        @Test
        @DisplayName("getLocalizedMessage() returns the same value as getMessage()")
        void getLocalizedMessage_matchesGetMessage() {
            ResourceNotFoundException ex = new ResourceNotFoundException(SAMPLE_MESSAGE);
            assertEquals(ex.getMessage(), ex.getLocalizedMessage());
        }

        @Test
        @DisplayName("toString() contains the class name and message")
        void toString_containsClassNameAndMessage() {
            ResourceNotFoundException ex = new ResourceNotFoundException(SAMPLE_MESSAGE);
            String result = ex.toString();
            assertThat(result)
                .contains("ResourceNotFoundException")
                .contains(SAMPLE_MESSAGE);
        }

        @Test
        @DisplayName("getStackTrace() is non-null and non-empty after construction")
        void getStackTrace_isNonNullAndNonEmpty() {
            ResourceNotFoundException ex = new ResourceNotFoundException(SAMPLE_MESSAGE);
            assertThat(ex.getStackTrace()).isNotNull().isNotEmpty();
        }

        @Test
        @DisplayName("getSuppressed() returns empty array — no suppressed exceptions added")
        void getSuppressed_returnsEmptyArray() {
            ResourceNotFoundException ex = new ResourceNotFoundException(SAMPLE_MESSAGE);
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
        @DisplayName("ResourceNotFoundException extends RuntimeException directly")
        void class_extendsRuntimeException() {
            assertEquals(
                RuntimeException.class,
                ResourceNotFoundException.class.getSuperclass()
            );
        }

        @Test
        @DisplayName("ResourceNotFoundException is an instance of RuntimeException")
        void instance_isInstanceOfRuntimeException() {
            ResourceNotFoundException ex = new ResourceNotFoundException(SAMPLE_MESSAGE);
            assertThat(ex).isInstanceOf(RuntimeException.class);
        }

        @Test
        @DisplayName("ResourceNotFoundException is an instance of Exception")
        void instance_isInstanceOfException() {
            ResourceNotFoundException ex = new ResourceNotFoundException(SAMPLE_MESSAGE);
            assertThat(ex).isInstanceOf(Exception.class);
        }

        @Test
        @DisplayName("ResourceNotFoundException is an instance of Throwable")
        void instance_isInstanceOfThrowable() {
            ResourceNotFoundException ex = new ResourceNotFoundException(SAMPLE_MESSAGE);
            assertThat(ex).isInstanceOf(Throwable.class);
        }

        @Test
        @DisplayName("ResourceNotFoundException is NOT a checked exception")
        void class_isNotCheckedException() {
            assertFalse(
                Exception.class.isAssignableFrom(ResourceNotFoundException.class)
                && !RuntimeException.class.isAssignableFrom(ResourceNotFoundException.class)
            );
        }

        @Test
        @DisplayName("ResourceNotFoundException and DuplicateResourceException share no subclass relationship")
        void class_hasNoSubclassRelationshipWithDuplicateResourceException() {
            assertFalse(
                ResourceNotFoundException.class.isAssignableFrom(DuplicateResourceException.class),
                "ResourceNotFoundException must not be a supertype of DuplicateResourceException"
            );
            assertFalse(
                DuplicateResourceException.class.isAssignableFrom(ResourceNotFoundException.class),
                "DuplicateResourceException must not be a supertype of ResourceNotFoundException"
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
        @DisplayName("Can be thrown and caught as ResourceNotFoundException")
        void canBeThrownAndCaughtAsItself() {
            assertThatThrownBy(() -> { throw new ResourceNotFoundException(SAMPLE_MESSAGE); })
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage(SAMPLE_MESSAGE);
        }

        @Test
        @DisplayName("Can be caught as RuntimeException (unchecked)")
        void canBeCaughtAsRuntimeException() {
            assertThatThrownBy(() -> { throw new ResourceNotFoundException(SAMPLE_MESSAGE); })
                .isInstanceOf(RuntimeException.class);
        }

        @Test
        @DisplayName("Can be caught as Exception")
        void canBeCaughtAsException() {
            assertThatThrownBy(() -> { throw new ResourceNotFoundException(SAMPLE_MESSAGE); })
                .isInstanceOf(Exception.class);
        }

        @Test
        @DisplayName("Message is preserved through a throw / catch cycle")
        void message_isPreservedThroughThrowCatch() {
            String message = "user with id '5' not found";
            try {
                throw new ResourceNotFoundException(message);
            } catch (ResourceNotFoundException ex) {
                assertEquals(message, ex.getMessage());
            }
        }

        @Test
        @DisplayName("Does NOT require a checked-exception declaration on the calling method")
        void doesNotRequireCheckedExceptionDeclaration() {
            Runnable thrower = () -> { throw new ResourceNotFoundException(SAMPLE_MESSAGE); };
            assertThatThrownBy(thrower::run).isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("NOT caught by a DuplicateResourceException catch block — exceptions are distinct")
        void notCaughtByDuplicateResourceExceptionBlock() {
            boolean caughtAsDuplicate = false;
            try {
                throw new ResourceNotFoundException(SAMPLE_MESSAGE);
            } catch (DuplicateResourceException ex) {
                caughtAsDuplicate = true;
            } catch (ResourceNotFoundException ex) {
                // expected path
            }
            assertFalse(caughtAsDuplicate,
                "ResourceNotFoundException must not be catchable as DuplicateResourceException");
        }
    }

    // =========================================================================
    // 5. @ResponseStatus annotation — HttpStatus.NOT_FOUND
    // =========================================================================
    @Nested
    @DisplayName("@ResponseStatus annotation")
    class ResponseStatusAnnotationTests {

        @Test
        @DisplayName("Class is annotated with @ResponseStatus")
        void class_hasResponseStatusAnnotation() {
            assertNotNull(
                ResourceNotFoundException.class.getAnnotation(ResponseStatus.class),
                "ResourceNotFoundException must be annotated with @ResponseStatus"
            );
        }

        @Test
        @DisplayName("@ResponseStatus value is HttpStatus.NOT_FOUND (404)")
        void responseStatus_valueIsNotFound() {
            ResponseStatus annotation =
                ResourceNotFoundException.class.getAnnotation(ResponseStatus.class);
            assertEquals(HttpStatus.NOT_FOUND, annotation.value());
        }

        @Test
        @DisplayName("@ResponseStatus HTTP status code is 404")
        void responseStatus_httpStatusCodeIs404() {
            ResponseStatus annotation =
                ResourceNotFoundException.class.getAnnotation(ResponseStatus.class);
            assertEquals(404, annotation.value().value());
        }

        @Test
        @DisplayName("@ResponseStatus is NOT HttpStatus.CONFLICT — correct status confirmed")
        void responseStatus_isNotConflict() {
            ResponseStatus annotation =
                ResourceNotFoundException.class.getAnnotation(ResponseStatus.class);
            assertNotEquals(HttpStatus.CONFLICT, annotation.value());
        }

        @Test
        @DisplayName("ResourceNotFoundException and DuplicateResourceException carry different HTTP statuses")
        void twoExceptions_carryDifferentHttpStatuses() {
            ResponseStatus notFoundAnnotation =
                ResourceNotFoundException.class.getAnnotation(ResponseStatus.class);
            ResponseStatus conflictAnnotation =
                DuplicateResourceException.class.getAnnotation(ResponseStatus.class);

            assertNotEquals(
                notFoundAnnotation.value(),
                conflictAnnotation.value(),
                "The two exception classes must map to different HTTP status codes"
            );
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
            assertThat(Modifier.isPublic(ResourceNotFoundException.class.getModifiers())).isTrue();
        }

        @Test
        @DisplayName("Class is concrete and non-abstract")
        void class_isConcreteAndNonAbstract() {
            assertFalse(Modifier.isAbstract(ResourceNotFoundException.class.getModifiers()));
        }

        @Test
        @DisplayName("Class is in the expected package")
        void class_isInCorrectPackage() {
            assertEquals("com.dto.exception", ResourceNotFoundException.class.getPackageName());
        }

        @Test
        @DisplayName("Class declares no instance fields of its own")
        void class_declaresNoInstanceFields() {
            long ownInstanceFields = java.util.Arrays.stream(
                    ResourceNotFoundException.class.getDeclaredFields())
                .filter(f -> !Modifier.isStatic(f.getModifiers()))
                .count();
            assertEquals(0, ownInstanceFields,
                "ResourceNotFoundException should declare no instance fields");
        }

        @Test
        @DisplayName("Class declares no additional non-synthetic methods beyond the constructor")
        void class_declaresNoAdditionalMethods() {
            // getDeclaredMethods() includes compiler-generated synthetic/bridge methods
            // (e.g. covariant return bridges added by javac for Serializable subtypes on JDK 17+).
            // We filter those out — only source-level declared methods count.
            long nonSyntheticMethods = java.util.Arrays.stream(
                    ResourceNotFoundException.class.getDeclaredMethods())
                .filter(m -> !m.isSynthetic() && !m.isBridge())
                .count();
            assertEquals(0, nonSyntheticMethods,
                "ResourceNotFoundException should declare no non-synthetic methods of its own");
        }
    }
}
