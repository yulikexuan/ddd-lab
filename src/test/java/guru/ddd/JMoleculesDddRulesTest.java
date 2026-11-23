//: guru.ddd.JMoleculesDddRulesTest.java

package guru.ddd;


import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.jmolecules.archunit.JMoleculesDddRules.aggregateReferencesShouldBeViaIdOrAssociation;
import static org.jmolecules.archunit.JMoleculesDddRules.all;
import static org.jmolecules.archunit.JMoleculesDddRules.annotatedEntitiesAndAggregatesNeedToHaveAnIdentifier;
import static org.jmolecules.archunit.JMoleculesDddRules.entitiesShouldBeDeclaredForUseInSameAggregate;
import static org.jmolecules.archunit.JMoleculesDddRules.valueObjectsMustNotReferToIdentifiables;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import java.io.IOException;
import java.lang.reflect.Modifier;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.EvaluationResult;
import net.bytebuddy.ByteBuddy;
import net.bytebuddy.description.annotation.AnnotationDescription;
import net.bytebuddy.dynamic.DynamicType;
import org.jmolecules.ddd.annotation.Identity;
import org.jmolecules.ddd.types.AggregateRoot;
import org.jmolecules.ddd.types.Association;
import org.jmolecules.ddd.types.Entity;
import org.jmolecules.ddd.types.Identifier;
import org.jmolecules.ddd.types.ValueObject;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;


@DisplayName("jMolecules DDD Rules Test - ")
@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
class JMoleculesDddRulesTest {

    @Test
    void valid_Slice_Passes_Every_Rule() {

        // Given
        JavaClasses valid = new ClassFileImporter().importClasses(
                ProductId.class,
                BacklogItemId.class,
                TaskId.class,
                Product.class,
                BacklogItem.class,
                Task.class);

        // When / Then
        entitiesShouldBeDeclaredForUseInSameAggregate()
                .allowEmptyShould(false)
                .check(valid);
        aggregateReferencesShouldBeViaIdOrAssociation().check(valid);
        valueObjectsMustNotReferToIdentifiables().allowEmptyShould(false)
                .check(valid);
        all().check(valid);
    }

    @Nested
    @DisplayName("Source fixtures: compile past jmolecules-apt, ArchUnit flags them - ")
    class Source_Fixtures {

        @ParameterizedTest
        @MethodSource
        void rule_Flags_Its_Fixture(ArchRule rule, Class<?> fixture) {

            // Given
            JavaClasses classes = new ClassFileImporter().importClasses(fixture);

            // When
            EvaluationResult result = rule.evaluate(classes);

            // Then
            assertThat(result.hasViolation()).isTrue();
            assertThat(result.getFailureReport().getDetails())
                    .anyMatch(detail -> detail.contains(fixture.getSimpleName()));
        }

        static Stream<Arguments> rule_Flags_Its_Fixture() {
            return Stream.of(
                    argumentSet("rule 1: entity held outside its aggregate",
                            entitiesShouldBeDeclaredForUseInSameAggregate(),
                            ProductHoldingTasks.class),
                    argumentSet("rule 2: collection of aggregate roots",
                            aggregateReferencesShouldBeViaIdOrAssociation(),
                            BacklogItemHoldingProducts.class)
            );
        }

        @Test
        void all_Flags_Both_Source_Fixtures() {

            // Given
            JavaClasses fixtures = new ClassFileImporter().importClasses(
                    ProductHoldingTasks.class,
                    BacklogItemHoldingProducts.class);

            // When
            EvaluationResult result = all().evaluate(fixtures);

            // Then
            assertThat(result.getFailureReport().getDetails())
                    .anyMatch(detail -> detail.contains(
                            "ProductHoldingTasks"))
                    .anyMatch(detail -> detail.contains(
                            "BacklogItemHoldingProducts"));
        }

        @Test
        void check_Throws_Where_Evaluate_Only_Reports() {

            // Given
            ArchRule rule = aggregateReferencesShouldBeViaIdOrAssociation();
            JavaClasses fixture = new ClassFileImporter()
                    .importClasses(BacklogItemHoldingProducts.class);

            // When
            EvaluationResult result = rule.evaluate(fixture);

            // Then
            assertThat(result.hasViolation()).isTrue();
            assertThatThrownBy(() -> rule.check(fixture))
                    .isInstanceOf(AssertionError.class)
                    .hasMessageContaining("BacklogItemHoldingProducts");
        }

    }

    @Nested
    @DisplayName("Generated fixtures: jmolecules-apt rejects them as source, ArchUnit flags the bytecode - ")
    class Generated_Fixtures {

        @Test
        void rule_3_Flags_An_Annotated_Aggregate_Without_Identity(
                @TempDir Path dir) throws IOException {

            // Given
            JavaClasses classes = imported(annotatedAggregateWithoutIdentity(), dir);

            // When
            EvaluationResult result = annotatedEntitiesAndAggregatesNeedToHaveAnIdentifier()
                    .evaluate(classes);

            // Then
            assertThat(result.hasViolation()).isTrue();
            assertThat(result.getFailureReport().getDetails())
                    .anyMatch(detail -> detail.contains(
                            "GeneratedAggregateWithoutIdentity"));
        }

        // E8
        @Test
        void all_Throws_When_The_Fixture_Class_Cannot_Be_Loaded(
                @TempDir Path dir) throws IOException {

            // Given
            JavaClasses classes = imported(annotatedAggregateWithoutIdentity(), dir);

            // When / Then
            assertThatThrownBy(() -> all().evaluate(classes))
                    .hasRootCauseInstanceOf(ClassNotFoundException.class);
        }

        @Test
        void rule_4_Flags_A_Value_Object_Referring_To_A_Product(@TempDir Path dir)
                throws IOException {

            // Given
            JavaClasses classes = imported(valueObjectReferringToProduct(), dir);

            // When
            EvaluationResult result = valueObjectsMustNotReferToIdentifiables()
                    .evaluate(classes);

            // Then
            assertThat(result.hasViolation()).isTrue();
            assertThat(result.getFailureReport().getDetails())
                    .anyMatch(detail -> detail.contains(
                            "GeneratedValueReferringToProduct"));
        }

        private static JavaClasses imported(DynamicType.Unloaded<?> type, Path dir)
                throws IOException {

            type.saveIn(dir.toFile());
            return new ClassFileImporter().importPath(dir);
        }

    }

    static DynamicType.Unloaded<?> annotatedAggregateWithoutIdentity() {
        return new ByteBuddy()
                .subclass(Object.class)
                .name("guru.ddd.GeneratedAggregateWithoutIdentity")
                .annotateType(AnnotationDescription.Builder.ofType(
                        org.jmolecules.ddd.annotation.AggregateRoot.class).build())
                .defineField("task", Task.class, Modifier.PUBLIC)
                .make();
    }

    static DynamicType.Unloaded<?> valueObjectReferringToProduct() {
        return new ByteBuddy()
                .subclass(Object.class)
                .name("guru.ddd.GeneratedValueReferringToProduct")
                .annotateType(AnnotationDescription.Builder.ofType(
                        org.jmolecules.ddd.annotation.ValueObject.class).build())
                .defineField("id", Product.class, Modifier.PRIVATE)
                .make();
    }

    static final class ProductHoldingTasks
            implements AggregateRoot<ProductHoldingTasks, ProductId> {

        @Identity
        private final ProductId id = new ProductId("product");

        private List<Task> tasks;

        @Override
        public ProductId getId() {
            return id;
        }
    }

    static final class BacklogItemHoldingProducts
            implements AggregateRoot<BacklogItemHoldingProducts, BacklogItemId> {

        private final BacklogItemId id = new BacklogItemId("backlog-item");

        private List<ProductHoldingTasks> tasks;

        @Override
        public BacklogItemId getId() {
            return id;
        }

    }

    record ProductId(String id) implements Identifier {

    }

    record BacklogItemId(String id) implements Identifier {

    }

    record TaskId(String id) implements Identifier {

    }

    static final class Product implements AggregateRoot<Product, ProductId> {

        private final ProductId id = new ProductId("product");

        @Override
        public ProductId getId() {
            return id;
        }
    }

    static final class BacklogItem
            implements AggregateRoot<BacklogItem, BacklogItemId> {

        private final BacklogItemId id = new BacklogItemId("backlog-item");

        private final ProductId productId = new ProductId("product");

        private final Association<Product, ProductId> product =
                Association.forId(productId);

        private final List<Task> tasks = new ArrayList<>();

        @Override
        public BacklogItemId getId() {
            return id;
        }
    }

    static final class Task implements Entity<BacklogItem, TaskId> {

        private final TaskId id = new TaskId("task");

        @Override
        public TaskId getId() {
            return id;
        }
    }

    // E4:
    static final class ProductE4 implements AggregateRoot<ProductE4, ProductE4Id> {
        private final  ProductE4Id id = new ProductE4Id("product");
        private Optional<Product> productOpt;
        @Override
        public ProductE4Id getId() { return id; }
    }

    record ProductE4Id(String id) implements Identifier {
    }

    // E5:
    record Data(List<Product> products) implements ValueObject {}

    // E6:
    @org.jmolecules.ddd.annotation.Entity
    static final class AnnotatedTask {
        @Identity
        private TaskId id;
    }

    @org.jmolecules.ddd.annotation.AggregateRoot
    static final class ProductE6 {
        @Identity
        private final ProductId id = new ProductId("product");
        private List<AnnotatedTask> tasks;
    }
}
