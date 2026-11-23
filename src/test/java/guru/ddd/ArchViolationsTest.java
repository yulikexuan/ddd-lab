//: guru.ddd.ArchViolationsTest.java

package guru.ddd;


import static com.tngtech.archunit.core.domain.JavaClass.Predicates.equivalentTo;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static guru.ddd.ArchViolations.originsOf;
import static java.lang.annotation.RetentionPolicy.RUNTIME;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import java.lang.annotation.Retention;
import java.util.Set;
import java.util.stream.Stream;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.EvaluationResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;


@DisplayName("Arch Violations Test - ")
@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
class ArchViolationsTest {

    private static final ArchRule CLASSES_MUST_NOT_DEPEND_ON_TARGETS = noClasses()
            .should()
            .dependOnClassesThat()
            .haveSimpleNameStartingWith("Target");

    @ParameterizedTest
    @MethodSource
    void origin_Is_The_Class_That_Owns_The_Dependency(Class<?> origin) {

        // Given
        JavaClasses classes = new ClassFileImporter().importClasses(
                origin, Target.class, TargetApi.class, TargetMarker.class);

        // When

        final EvaluationResult evaluate =
                CLASSES_MUST_NOT_DEPEND_ON_TARGETS.evaluate(classes);
        final Set<String> origins = originsOf(evaluate);

        // Then
        assertThat(origins).containsExactly(origin.getName());
    }

    static Stream<Arguments> origin_Is_The_Class_That_Owns_The_Dependency() {
        return Stream.of(
                argumentSet("field", FieldOrigin.class),
                argumentSet("method parameter", MethodOrigin.class),
                argumentSet("constructor call", ConstructorOrigin.class),
                argumentSet("class implements", ClassOrigin.class),
                argumentSet("interface extends", InterfaceOrigin.class),
                argumentSet("annotated parameter", ParameterOrigin.class),
                argumentSet("static initializer", StaticInitializerOrigin.class));
    }

    @Test
    void layered_Violations_Of_The_Same_Class_Collapse_To_One_Origin() {

        // Given / one dependency, broken from both ends like ensureHexagonal reports it
        ArchRule layers = layeredArchitecture()
                .consideringOnlyDependenciesInLayers()
                .layer("Core").definedBy(equivalentTo(FieldOrigin.class))
                .layer("Adapter").definedBy(equivalentTo(Target.class))
                .whereLayer("Core").mayNotAccessAnyLayer()
                .whereLayer("Adapter").mayNotBeAccessedByAnyLayer();
        JavaClasses classes = new ClassFileImporter().importClasses(FieldOrigin.class, Target.class);

        // When
        EvaluationResult result = layers.evaluate(classes);

        // Then
        assertThat(result.getFailureReport().getDetails()).hasSize(2);
        assertThat(originsOf(result)).containsExactly(FieldOrigin.class.getName());
    }

    @Test
    void passing_Rule_Has_No_Origins() {

        // Given
        JavaClasses classes = new ClassFileImporter().importClasses(Target.class);

        // When
        Set<String> origins = originsOf(CLASSES_MUST_NOT_DEPEND_ON_TARGETS.evaluate(classes));

        // Then
        assertThat(origins).isEmpty();
    }

    @Test
    void violation_That_Is_Not_A_Dependency_Is_Rejected() {

        // Given
        EvaluationResult result = classes().should().haveSimpleName("Other")
                .evaluate(new ClassFileImporter().importClasses(Target.class));

        // When / Then
        assertThatThrownBy(() -> originsOf(result))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(Target.class.getName());
    }

    static class Target {
    }

    interface TargetApi {
    }

    @Retention(RUNTIME)
    @interface TargetMarker {
    }

    static class FieldOrigin {
        Target target;
    }

    static class MethodOrigin {
        void save(Target target) {
        }
    }

    static class ConstructorOrigin {
        ConstructorOrigin() {
            new Target();
        }
    }

    static class ClassOrigin implements TargetApi {
    }

    interface InterfaceOrigin extends TargetApi {
    }

    static class ParameterOrigin {
        void run(@TargetMarker String value) {
        }
    }

    static class StaticInitializerOrigin {
        static final Object TARGET = new Target();
    }

}
