//: guru.ddd.identityaccess.HexagonalArchitectureTest.java

package guru.ddd.identityaccess;


import static com.tngtech.archunit.base.DescribedPredicate.describe;
import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.equivalentTo;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static guru.ddd.ArchViolations.originsOf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.jmolecules.archunit.JMoleculesArchitectureRules.VerificationDepth.SEMI_STRICT;
import static org.jmolecules.archunit.JMoleculesArchitectureRules.VerificationDepth.STRICT;
import static org.jmolecules.archunit.JMoleculesArchitectureRules.ensureHexagonal;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import java.lang.annotation.Annotation;
import java.util.Set;
import java.util.stream.Stream;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaAnnotation;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import guru.ddd.identityaccess.application.TenantApplicationService;
import guru.ddd.identityaccess.domain.model.identity.Tenant;
import guru.ddd.identityaccess.domain.model.identity.TenantRepository;
import guru.ddd.identityaccess.port.adapter.persistence.InMemoryTenantRepository;
import org.jmolecules.architecture.hexagonal.Application;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.jmolecules.architecture.hexagonal.SecondaryPort;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;


@DisplayName("Hexagonal Architecture Test (identityaccess) - ")
@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
class HexagonalArchitectureTest {

    private static final JavaClasses IDENTITY_ACCESS = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("guru.ddd.identityaccess");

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
                    argumentSet("domain.model.identity is application core",
                            Tenant.class, Application.class),
                    argumentSet("application is application core",
                            TenantApplicationService.class, Application.class),
                    argumentSet("port.adapter.persistence is a secondary adapter",
                            InMemoryTenantRepository.class, SecondaryAdapter.class));
        }

        @Test
        void tenantRepository_Is_A_Secondary_Port() {

            // Given
            final var isSecondaryPort =
                    TenantRepository.class.isAnnotationPresent(SecondaryPort.class);

            // When / Then
            assertThat(isSecondaryPort).isTrue();
        }

        @Test
        void no_Other_Type_Carries_A_Hexagonal_Stereotype() {

            // Given / hexagonal predicate
            DescribedPredicate<JavaAnnotation<?>> hexagonal = describe(
                    "a hexagonal stereotype",
                    annotation -> annotation.getRawType()
                            .getPackageName()
                            .equals(Application.class.getPackageName()));

            // When / Then : every remaining class must have no hexagonal annotation; otherwise it throws and lists the offenders
            noClasses().that().doNotHaveSimpleName("package-info") // skips package-info
                    .and(not(equivalentTo(TenantRepository.class))) // skips the one type that's supposed to carry a stereotype
                    .should()
                    .beAnnotatedWith(hexagonal)
                    .check(IDENTITY_ACCESS);
        }

    }

    @Nested
    @DisplayName("Verification depth - ")
    class Verification_Depth {

        @Test
        void model_Satisfies_Semi_Strict() {

            // When / Then
            ensureHexagonal(SEMI_STRICT).check(IDENTITY_ACCESS);
        }

        @Test
        void strict_Flags_Only_The_Secondary_Port_And_Its_Adapter() {

            // When
            final Set<String> flagged = originsOf(
                    ensureHexagonal(STRICT).evaluate(IDENTITY_ACCESS));

            // Then
            assertThat(flagged).containsExactlyInAnyOrder(
                    TenantRepository.class.getName(),
                    InMemoryTenantRepository.class.getName());
        }

    }

    @Test
    void core_Is_Spring_Free() {

        // Given
        final String[] packageNames = {
                "guru.ddd.identityaccess.domain..",
                "guru.ddd.identityaccess.application.." };

        // When / Then
        noClasses().that().resideInAnyPackage(packageNames)
                .should()
                .dependOnClassesThat()
                .resideInAPackage("org.springframework..")
                .check(IDENTITY_ACCESS);
    }

}
