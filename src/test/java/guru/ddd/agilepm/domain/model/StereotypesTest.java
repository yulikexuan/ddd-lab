//: guru.ddd.agilepm.domain.model.StereotypesTest.java

package guru.ddd.agilepm.domain.model;


import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.equivalentTo;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static guru.ddd.DddRules.GET_ID_MUST_READ_THE_IDENTITY_FIELD;
import static guru.ddd.DddRules.VALUE_TYPES_MUST_NOT_BE_ENTITIES_OR_AGGREGATES;
import static guru.ddd.DddRules.VALUE_TYPES_MUST_NOT_BE_IDENTIFIABLE;
import static guru.ddd.DddRules.VALUE_TYPES_MUST_NOT_DECLARE_IDENTITY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.jmolecules.archunit.JMoleculesDddRules.aggregateReferencesShouldBeViaIdOrAssociation;
import static org.jmolecules.archunit.JMoleculesDddRules.all;
import static org.jmolecules.archunit.JMoleculesDddRules.annotatedEntitiesAndAggregatesNeedToHaveAnIdentifier;
import static org.jmolecules.archunit.JMoleculesDddRules.entitiesShouldBeDeclaredForUseInSameAggregate;
import static org.jmolecules.archunit.JMoleculesDddRules.valueObjectsMustNotReferToIdentifiables;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import guru.ddd.agilepm.domain.model.product.Product;
import guru.ddd.agilepm.domain.model.product.ProductId;
import guru.ddd.agilepm.domain.model.product.backlogitem.BacklogItem;
import guru.ddd.agilepm.domain.model.product.backlogitem.BacklogItemId;
import guru.ddd.agilepm.domain.model.product.backlogitem.Task;
import guru.ddd.agilepm.domain.model.product.backlogitem.TaskId;
import org.jmolecules.ddd.annotation.Identity;
import org.jmolecules.ddd.types.AggregateRoot;
import org.jmolecules.ddd.types.Entity;
import org.jmolecules.ddd.types.Identifier;
import org.jmolecules.ddd.types.ValueObject;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.modulith.core.ApplicationModule;
import org.springframework.modulith.core.ApplicationModules;


@DisplayName("Stereotypes Test (agilepm) - ")
@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
class StereotypesTest {

    private static final JavaClasses AGILE_PM_MODEL = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("guru.ddd.agilepm.domain.model");

    @Nested
    @DisplayName("Types declare the stereotypes, @Identity marks the id fields - ")
    class Stereotypes {

        @Test
        void product_Is_An_Aggregate_Root_Identified_By_ProductId() {

            // When / Then
            assertThat(typeArguments(Product.class, AggregateRoot.class))
                    .containsExactly(Product.class, ProductId.class);
        }

        @Test
        void backlogItem_Is_An_Aggregate_Root_Identified_By_BacklogItemId() {

            // When / Then
            assertThat(typeArguments(BacklogItem.class, AggregateRoot.class))
                    .containsExactly(BacklogItem.class, BacklogItemId.class);
        }

        @Test
        void task_Is_An_Entity_Of_BacklogItem_Identified_By_TaskId() {

            // When / Then
            assertThat(typeArguments(Task.class, Entity.class))
                    .containsExactly(BacklogItem.class, TaskId.class);
            assertThat(AggregateRoot.class.isAssignableFrom(Task.class)).isFalse();
        }

        @ParameterizedTest
        @MethodSource
        void marks_Exactly_One_Identity_Field(Class<?> type, Class<?> idType) {

            // When
            List<Field> identityFields = Arrays.stream(type.getDeclaredFields())
                    .filter(field -> field.isAnnotationPresent(Identity.class))
                    .toList();

            // Then
            assertThat(identityFields).singleElement()
                    .extracting(Field::getType)
                    .isEqualTo(idType);
        }

        static Stream<Arguments> marks_Exactly_One_Identity_Field() {
            return Stream.of(
                    argumentSet("Product", Product.class, ProductId.class),
                    argumentSet("BacklogItem", BacklogItem.class, BacklogItemId.class),
                    argumentSet("Task", Task.class, TaskId.class));
        }

        @ParameterizedTest
        @MethodSource
        void id_Is_An_Identifier_And_A_Value_Object(Class<?> idType) {

            // When / Then
            assertThat(idType).isAssignableTo(Identifier.class)
                    .isAssignableTo(ValueObject.class);
        }

        static Stream<Arguments> id_Is_An_Identifier_And_A_Value_Object() {
            return Stream.of(
                    argumentSet("ProductId", ProductId.class),
                    argumentSet("BacklogItemId", BacklogItemId.class),
                    argumentSet("TaskId", TaskId.class));
        }

        @Test
        void identity_Is_The_Only_Ddd_Annotation() {

            // Given
            ArchRule onlyIdentity = noClasses().should()
                    .dependOnClassesThat(resideInAPackage(
                            "org.jmolecules.ddd.annotation..")
                            .and(not(equivalentTo(Identity.class))));

            // When / Then
            onlyIdentity.check(AGILE_PM_MODEL);
        }

        private static List<Object> typeArguments(Class<?> type, Class<?> stereotype) {

            final var genericInterfaces =
                    Arrays.stream(type.getGenericInterfaces());

            var typeArgs = genericInterfaces
                    .filter(ParameterizedType.class::isInstance)
                    .map(ParameterizedType.class::cast)
                    .filter(declared -> declared.getRawType() == stereotype)
                    .findFirst()
                    .map(declared -> List.<Object> of(declared.getActualTypeArguments()))
                    .orElseGet(List::of);

            return typeArgs;
        }

    }

    @Nested
    @DisplayName("jMolecules and project DDD rules (ArchUnit) accept the model - ")
    class Ddd_Rules {

        @ParameterizedTest
        @MethodSource
        void model_Satisfies(ArchRule rule) {

            // When / Then
            rule.check(AGILE_PM_MODEL);
        }

        static Stream<Arguments> model_Satisfies() {
            return Stream.of(
                    argumentSet("rule 1: entities declared for use in same aggregate",
                            entitiesShouldBeDeclaredForUseInSameAggregate().allowEmptyShould(false)),
                    argumentSet("rule 2: aggregate references via id or association",
                            aggregateReferencesShouldBeViaIdOrAssociation()),
                    argumentSet("rule 4: value objects must not refer to identifiables",
                            valueObjectsMustNotReferToIdentifiables().allowEmptyShould(false)),
                    argumentSet("all four rules", all()),
                    argumentSet("value types must not be identifiable",
                            VALUE_TYPES_MUST_NOT_BE_IDENTIFIABLE),
                    argumentSet("value types must not be entities or aggregates",
                            VALUE_TYPES_MUST_NOT_BE_ENTITIES_OR_AGGREGATES),
                    argumentSet("value types must not declare identity",
                            VALUE_TYPES_MUST_NOT_DECLARE_IDENTITY),
                    argumentSet("getId() reads the @Identity field",
                            GET_ID_MUST_READ_THE_IDENTITY_FIELD.allowEmptyShould(false)));
        }

        @Test
        void rule_3_Has_Nothing_To_Check_In_A_Typed_Model() {

            // Given
            ArchRule rule3 = annotatedEntitiesAndAggregatesNeedToHaveAnIdentifier()
                    .allowEmptyShould(false);

            // When / Then
            assertThatThrownBy(() -> rule3.evaluate(AGILE_PM_MODEL))
                    .isInstanceOf(AssertionError.class)
                    .hasMessageContaining("failed to check any classes");
        }

    }

    @Nested
    @TestInstance(TestInstance.Lifecycle.PER_CLASS)
    @DisplayName("Spring Modulith detects the stereotypes - ")
    class Modulith {

        private ApplicationModule agilePm;

        @BeforeAll
        void detect_Modules() {
            agilePm = ApplicationModules.of(
                            "guru.ddd",
                            resideInAPackage("guru.ddd.config.."))
                    .getModuleByName("agilepm")
                    .orElseThrow();
        }

        @Test
        void lists_Product_And_BacklogItem_As_Aggregate_Roots() {

            // When
            List<String> aggregateRoots = names(agilePm.getAggregateRoots());

            // Then
            assertThat(aggregateRoots).containsExactlyInAnyOrder(
                    Product.class.getName(), BacklogItem.class.getName());
        }

        @Test
        void lists_The_Ids_As_Value_Types() {

            // When
            List<String> valueTypes = names(agilePm.getValueTypes());

            // Then
            assertThat(valueTypes).containsExactlyInAnyOrder(
                    ProductId.class.getName(),
                    BacklogItemId.class.getName(),
                    TaskId.class.getName());
        }

        private static List<String> names(List<JavaClass> types) {
            return types.stream().map(JavaClass::getName).toList();
        }

    }

}
