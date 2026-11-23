//: guru.ddd.DomainRulesTest.java

package guru.ddd;


import static guru.ddd.ArchViolations.originsOf;
import static guru.ddd.DomainRules.DOMAIN_MODEL_MUST_NOT_DEPEND_ON_OUTER_LAYERS;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import guru.ddd.hexagonal.application.ModelQueries;
import guru.ddd.hexagonal.domain.model.DomainToAdapter;
import guru.ddd.hexagonal.domain.model.Model;
import guru.ddd.hexagonal.domain.model.ModelRepository;
import guru.ddd.hexagonal.domain.model.sub.SubPackageToAdapter;
import guru.ddd.hexagonal.port.adapter.InMemoryModelRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Test;


@DisplayName("Domain Rules Test - ")
@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
class DomainRulesTest {

    @Test
    void accepts_A_Domain_That_Reaches_The_Adapter_Only_Through_Its_Port() {

        // Given
        JavaClasses clean = new ClassFileImporter().importClasses(
                Model.class,
                ModelRepository.class,
                ModelQueries.class,
                InMemoryModelRepository.class);

        // When / Then
        DOMAIN_MODEL_MUST_NOT_DEPEND_ON_OUTER_LAYERS.check(clean);
    }

    @Test
    void flags_The_Domain_Depending_On_An_Adapter() {

        // Given
        JavaClasses broken = new ClassFileImporter().importClasses(
                Model.class,
                DomainToAdapter.class,
                InMemoryModelRepository.class);

        // When
        Set<String> flagged = originsOf(
                DOMAIN_MODEL_MUST_NOT_DEPEND_ON_OUTER_LAYERS.evaluate(broken));

        // Then
        assertThat(flagged).containsExactly(DomainToAdapter.class.getName());
    }

    @Test
    void flags_A_Sub_Package_That_EnsureHexagonal_Misses() {

        // Given
        JavaClasses broken = new ClassFileImporter().importClasses(
                Model.class,
                SubPackageToAdapter.class,
                InMemoryModelRepository.class);

        // When
        Set<String> flagged = originsOf(
                DOMAIN_MODEL_MUST_NOT_DEPEND_ON_OUTER_LAYERS.evaluate(broken));

        // Then
        assertThat(flagged).containsExactly(SubPackageToAdapter.class.getName());
    }

}
