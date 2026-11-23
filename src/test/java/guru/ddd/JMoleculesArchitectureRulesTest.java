//: guru.ddd.JMoleculesArchitectureRulesTest.java

package guru.ddd;


import static guru.ddd.ArchViolations.originsOf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.jmolecules.archunit.JMoleculesArchitectureRules.VerificationDepth.LENIENT;
import static org.jmolecules.archunit.JMoleculesArchitectureRules.VerificationDepth.SEMI_STRICT;
import static org.jmolecules.archunit.JMoleculesArchitectureRules.VerificationDepth.STRICT;
import static org.jmolecules.archunit.JMoleculesArchitectureRules.ensureHexagonal;

import java.util.Set;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import guru.ddd.hexagonal.application.ModelQueries;
import guru.ddd.hexagonal.domain.model.DomainToAdapter;
import guru.ddd.hexagonal.domain.model.ModelRepository;
import guru.ddd.hexagonal.domain.model.sub.SubPackageToAdapter;
import guru.ddd.hexagonal.port.adapter.InMemoryModelRepository;
import org.jmolecules.archunit.JMoleculesArchitectureRules.StereotypeLookup;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;


@DisplayName("jMolecules Architecture Rules Test - ")
@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
class JMoleculesArchitectureRulesTest {

    private static final JavaClasses FIXTURES =
            new ClassFileImporter().importPackages("guru.ddd.hexagonal");

    private static Set<String> flaggedBy(ArchRule rule) {
        return originsOf(rule.evaluate(FIXTURES));
    }

    @Nested
    @DisplayName("The verification depth decides who may use core types - ")
    class Verification_Depth {

        @Test
        void lenient_Flags_Only_The_Core_Depending_On_An_Adapter() {

            // When
            Set<String> flagged = flaggedBy(ensureHexagonal(LENIENT));

            // Then
            assertThat(flagged).containsExactly(DomainToAdapter.class.getName());
        }

        @Test
        void semi_Strict_Also_Flags_A_Primary_Port_Using_A_Core_Type() {

            // When
            Set<String> flagged = flaggedBy(ensureHexagonal(SEMI_STRICT));

            // Then
            assertThat(flagged).containsExactlyInAnyOrder(
                    DomainToAdapter.class.getName(),
                    ModelQueries.class.getName());
        }

        @Test
        void strict_Also_Flags_The_Secondary_Port_And_Adapter_Using_A_Core_Type() {

            // When
            Set<String> flagged = flaggedBy(ensureHexagonal(STRICT));

            // Then
            assertThat(flagged).containsExactlyInAnyOrder(
                    DomainToAdapter.class.getName(),
                    ModelQueries.class.getName(),
                    ModelRepository.class.getName(),
                    InMemoryModelRepository.class.getName());
        }

        @Test
        void no_Arg_Variant_Is_Strict() {

            // When
            Set<String> flagged = flaggedBy(ensureHexagonal());

            // Then
            assertThat(flagged).isNotEmpty()
                    .isEqualTo(flaggedBy(ensureHexagonal(STRICT)));
        }

    }

    @Nested
    @DisplayName("A package stereotype covers its own package only - ")
    class Package_Lookup {

        @Test
        void default_Lookup_Leaves_A_Sub_Package_Unannotated() {

            // When
            Set<String> flagged = flaggedBy(ensureHexagonal(LENIENT));

            // Then
            assertThat(flagged).contains(DomainToAdapter.class.getName())
                    .doesNotContain(SubPackageToAdapter.class.getName());
        }

        @Test
        void parent_Package_Traversal_Covers_The_Sub_Package() {

            // Given
            StereotypeLookup traversing = StereotypeLookup.defaultLookup()
                    .withParentPackageTraversal();

            // When
            Set<String> flagged = flaggedBy(ensureHexagonal(LENIENT, traversing));

            // Then
            assertThat(flagged).containsExactlyInAnyOrder(
                    DomainToAdapter.class.getName(),
                    SubPackageToAdapter.class.getName());
        }

    }

}
