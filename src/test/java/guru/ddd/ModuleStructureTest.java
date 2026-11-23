//: guru.ddd.ModuleStructureTest.java

package guru.ddd;


import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static org.assertj.core.api.Assertions.assertThat;
import static org.jmolecules.archunit.JMoleculesArchitectureRules.VerificationDepth.SEMI_STRICT;
import static org.jmolecules.archunit.JMoleculesArchitectureRules.ensureHexagonal;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.core.VerificationOptions;


@DisplayName("Module Structure Test - ")
@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
class ModuleStructureTest {

    private static final String BASE_PACKAGE = "guru.ddd";
    private static final int MODULE_COUNT = 4;

    @Test
    void ddd_Modules_Form_A_Valid_Structure_With_Only_Exposed_Cross_Module_Access() {

        // Given
        final ApplicationModules modules = ApplicationModules.of(
                BASE_PACKAGE,
                resideInAPackage("guru.ddd.config.."));

        // When
        List<String> moduleNames = modules.stream()
                .map(m -> m.getIdentifier().toString())
                .toList();

        // Then
        // Defaults: JMoleculesDddRules.all() + ensureHexagonal(LENIENT)
        modules.verify(VerificationOptions.defaults()
                // and… copies the default list and appends yours: DDD rules, LENIENT, then SEMI_STRICT.
                .andAdditionalVerifications(ensureHexagonal(SEMI_STRICT)));
                // .withAdditionalVerifications(ensureHexagonal(SEMI_STRICT)));
                // with… discards the defaults and keeps only yours: SEMI_STRICT.
                // The Javadoc says "Disables the ones executed by default."
        assertThat(moduleNames).hasSize(MODULE_COUNT)
                .containsExactlyInAnyOrder("common", "identityaccess", "collaboration", "agilepm");
    }

}
