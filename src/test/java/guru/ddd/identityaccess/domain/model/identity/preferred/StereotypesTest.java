//: guru.ddd.identityaccess.domain.model.identity.preferred.StereotypesTest.java

package guru.ddd.identityaccess.domain.model.identity.preferred;


import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.equivalentTo;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static guru.ddd.DddRules.GET_ID_MUST_READ_THE_IDENTITY_FIELD;
import static guru.ddd.DddRules.VALUE_TYPES_MUST_NOT_BE_ENTITIES_OR_AGGREGATES;
import static guru.ddd.DddRules.VALUE_TYPES_MUST_NOT_BE_IDENTIFIABLE;
import static guru.ddd.DddRules.VALUE_TYPES_MUST_NOT_DECLARE_IDENTITY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.InstanceOfAssertFactories.ARRAY;
import static org.jmolecules.archunit.JMoleculesDddRules.aggregateReferencesShouldBeViaIdOrAssociation;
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
import org.jmolecules.ddd.annotation.Identity;
import org.jmolecules.ddd.types.AggregateRoot;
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


@DisplayName("Stereotypes Test (preferred model) - ")
@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
class StereotypesTest {

    private static final JavaClasses PREFERRED_MODEL = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackagesOf(Tenant.class);

    @Nested
    @DisplayName("Types declare the stereotypes, @Identity marks the id field - ")
    class Stereotypes {

        @Test
        void Tenant_Is_An_Aggregate_Root_Identified_By_TenantId() {

            // When
            Stream<ParameterizedType> declared = Arrays.stream(Tenant.class.getGenericInterfaces())
                    .filter(ParameterizedType.class::isInstance)
                    .map(ParameterizedType.class::cast);

            // Then
            assertThat(declared)
                    .filteredOn(type -> type.getRawType()
                            == AggregateRoot.class)
                    .singleElement()
                    .extracting(ParameterizedType::getActualTypeArguments,
                            ARRAY)
                    .containsExactly(Tenant.class, TenantId.class);
        }

        @Test
        void Tenant_Marks_Exactly_One_Identity_Field_Of_Type_TenantId() {

            // When
            List<Field> identityFields = Arrays.stream(Tenant.class.getDeclaredFields())
                    .filter(field -> field.isAnnotationPresent(Identity.class))
                    .toList();

            // Then
            assertThat(identityFields).singleElement()
                    .extracting(Field::getType)
                    .isEqualTo(TenantId.class);
        }

        @Test
        void TenantId_Is_An_Identifier_And_A_Value_Object() {

            // When / Then
            assertThat(TenantId.class)
                    .isAssignableTo(Identifier.class)
                    .isAssignableTo(ValueObject.class);
        }

        @Test
        void FullName_Is_A_Value_Object() {

            // When / Then
            assertThat(FullName.class).isAssignableTo(ValueObject.class);
        }

        @Test
        void Identity_Is_The_Only_Ddd_Annotation() {

            // Given
            ArchRule onlyIdentity = noClasses().should()
                    .dependOnClassesThat(resideInAPackage(
                            "org.jmolecules.ddd.annotation..")
                            .and(not(equivalentTo(Identity.class))));

            // When / Then
            onlyIdentity.check(PREFERRED_MODEL);
        }

        @Test
        void Preferred_Model_Does_Not_Depend_On_The_Other_Identity_Models() {

            // Given
            ArchRule selfContained = noClasses().should()
                    .dependOnClassesThat()
                    .resideInAnyPackage(
                            "..identity.annotated..",
                            "..identity.typed..",
                            "..identity.hybrid..");

            // When / Then
            selfContained.check(PREFERRED_MODEL);
        }

    }

    @Nested
    @DisplayName("jMolecules and project DDD rules (ArchUnit) accept the model - ")
    class Ddd_Rules {

        @ParameterizedTest
        @MethodSource
        void Model_Satisfies(ArchRule rule) {

            // When / Then
            rule.check(PREFERRED_MODEL);
        }

        static Stream<Arguments> Model_Satisfies() {
            return Stream.of(
                    argumentSet("annotated aggregates need an identifier",
                            annotatedEntitiesAndAggregatesNeedToHaveAnIdentifier()),
                    argumentSet("value objects must not refer to identifiables",
                            valueObjectsMustNotReferToIdentifiables()),
                    argumentSet("aggregate references via id or association",
                            aggregateReferencesShouldBeViaIdOrAssociation()),
                    argumentSet("entities declared for use in same aggregate",
                            entitiesShouldBeDeclaredForUseInSameAggregate()),
                    argumentSet("value types must not be identifiable",
                            VALUE_TYPES_MUST_NOT_BE_IDENTIFIABLE),
                    argumentSet("value types must not be entities or aggregates",
                            VALUE_TYPES_MUST_NOT_BE_ENTITIES_OR_AGGREGATES),
                    argumentSet("value types must not declare identity",
                            VALUE_TYPES_MUST_NOT_DECLARE_IDENTITY),
                    argumentSet("getId() reads the @Identity field",
                            GET_ID_MUST_READ_THE_IDENTITY_FIELD.allowEmptyShould(
                                    false)));
        }

    }

    @Nested
    @TestInstance(TestInstance.Lifecycle.PER_CLASS)
    @DisplayName("Spring Modulith detects the stereotypes - ")
    class Modulith {

        private ApplicationModule identityAccess;

        @BeforeAll
        void Detect_Modules() {
            identityAccess = ApplicationModules.of(
                            "guru.ddd",
                            resideInAPackage("guru.ddd.config.."))
                    .getModuleByName("identityaccess")
                    .orElseThrow();
        }

        @Test
        void Lists_Tenant_As_Aggregate_Root_Of_Identity_Access() {

            // When
            List<String> aggregateRoots = names(identityAccess.getAggregateRoots());

            // Then
            assertThat(aggregateRoots).contains(Tenant.class.getName())
                    .doesNotContain(FullName.class.getName(),
                            TenantId.class.getName());
        }

        @Test
        void Lists_FullName_And_TenantId_As_Value_Types() {

            // When
            List<String> valueTypes = names(identityAccess.getValueTypes());

            // Then
            assertThat(valueTypes)
                    .contains(FullName.class.getName(),
                            TenantId.class.getName())
                    .doesNotContain(Tenant.class.getName());
        }

        private static List<String> names(List<JavaClass> types) {
            return types.stream().map(JavaClass::getName).toList();
        }

    }

}
