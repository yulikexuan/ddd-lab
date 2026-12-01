//: guru.ddd.collaboration.HexagonalArchitectureTest.java

package guru.ddd.collaboration;


import static com.tngtech.archunit.base.DescribedPredicate.describe;
import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.ANNOTATIONS;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.equivalentTo;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.SoftAssertions.assertSoftly;
import static org.jmolecules.archunit.JMoleculesArchitectureRules.VerificationDepth.SEMI_STRICT;
import static org.jmolecules.archunit.JMoleculesArchitectureRules.ensureHexagonal;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import java.lang.annotation.Annotation;
import java.util.stream.Stream;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaAnnotation;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import guru.ddd.collaboration.application.ProvisionedTenants;
import guru.ddd.collaboration.port.adapter.messaging.TenantProvisionedListener;
import org.jmolecules.architecture.hexagonal.Application;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.jmolecules.architecture.hexagonal.PrimaryPort;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;


@DisplayName("Hexagonal Architecture Test (collaboration) - ")
@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
class HexagonalArchitectureTest {

    private static final JavaClasses COLLABORATION = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("guru.ddd.collaboration");

    private static final JavaClasses BOTH_MODULES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("guru.ddd.identityaccess", "guru.ddd.collaboration");

    @Nested
    @DisplayName("Stereotypes sit on packages, the port on its type - ")
    class Stereotype_Placement {

        @ParameterizedTest
        @MethodSource
        void package_Carries_The_Stereotype(
                Class<?> member, Class<? extends Annotation> stereotype) {

            // When
            boolean annotated = member.getPackage().isAnnotationPresent(stereotype);

            // Then
            assertThat(annotated)
                    .as("package-info of %s annotated @%s",
                            member.getPackageName(),
                            stereotype.getSimpleName())
                    .isTrue();
        }

        static Stream<Arguments> package_Carries_The_Stereotype() {
            return Stream.of(
                    argumentSet("application is application core",
                            ProvisionedTenants.class, Application.class),
                    argumentSet("port.adapter.messaging is a primary adapter",
                            TenantProvisionedListener.class, PrimaryAdapter.class));
        }

        @Test
        void provisionedTenants_Is_A_Primary_Port_Interface() {

            // When / Then
            assertSoftly(softly -> {
                softly.assertThat(ProvisionedTenants.class.isInterface())
                        .as("interface").isTrue();
                softly.assertThat(ProvisionedTenants.class.isAnnotationPresent(PrimaryPort.class))
                        .as("annotated @PrimaryPort").isTrue();
            });
        }

        @Test
        void no_Other_Type_Carries_A_Hexagonal_Stereotype() {

            // Given
            DescribedPredicate<JavaAnnotation<?>> hexagonal = describe(
                    "a hexagonal stereotype",
                    annotation -> annotation.getRawType()
                            .getPackageName()
                            .equals(Application.class.getPackageName()));

            // When / Then
            noClasses().that().doNotHaveSimpleName("package-info")
                    .and(not(equivalentTo(ProvisionedTenants.class)))
                    .should()
                    .beAnnotatedWith(hexagonal)
                    .check(COLLABORATION);
        }

    }

    @Test
    void both_Modules_Satisfy_Semi_Strict_Together() {

        // When / Then
        ensureHexagonal(SEMI_STRICT).check(BOTH_MODULES);
    }

    @Test
    void core_Is_Spring_Free() {

        // Given
        DescribedPredicate<JavaClass> springExceptModulithApiAnnotations =
                resideInAPackage("org.springframework..")
                        .and(not(resideInAPackage("org.springframework.modulith").and(ANNOTATIONS)))
                        .as("Spring, except Modulith's API annotations");

        // When / Then
        noClasses().that().resideInAPackage("guru.ddd.collaboration.application..")
                .should()
                .dependOnClassesThat(springExceptModulithApiAnnotations)
                .check(COLLABORATION);
    }

}
