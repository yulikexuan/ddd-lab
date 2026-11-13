//: guru.ddd.DddRulesTest.java

package guru.ddd;


import static guru.ddd.DddRules.AGGREGATE_ROOTS_MUST_BE_TYPED;
import static guru.ddd.DddRules.ENTITIES_MUST_BE_TYPED;
import static guru.ddd.DddRules.ENTITIES_MUST_NOT_HOLD_AGGREGATES;
import static guru.ddd.DddRules.GET_ID_MUST_READ_THE_IDENTITY_FIELD;
import static guru.ddd.DddRules.VALUE_TYPES_MUST_NOT_BE_ENTITIES_OR_AGGREGATES;
import static guru.ddd.DddRules.VALUE_TYPES_MUST_NOT_BE_IDENTIFIABLE;
import static guru.ddd.DddRules.VALUE_TYPES_MUST_NOT_DECLARE_IDENTITY;
import static guru.ddd.DddRules.VALUE_TYPES_MUST_NOT_HOLD_ENTITIES_OR_AGGREGATES;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.EvaluationResult;
import org.jmolecules.ddd.annotation.AggregateRoot;
import org.jmolecules.ddd.annotation.Entity;
import org.jmolecules.ddd.annotation.Identity;
import org.jmolecules.ddd.annotation.ValueObject;
import org.jmolecules.ddd.types.Association;
import org.jmolecules.ddd.types.Identifiable;
import org.jmolecules.ddd.types.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;


@DisplayName("DDD Rules Test - ")
@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
class DddRulesTest {

    @ParameterizedTest
    @MethodSource
    void Rule_Accepts_Plain_Values_Identifiers_And_Aggregates(ArchRule rule) {

        // Given
        JavaClasses valid = new ClassFileImporter().importClasses(
                AnnotatedValue.class,
                TypedValue.class,
                TypedId.class,
                ValueReferencingId.class,
                AnnotatedAggregate.class,
                TypedAggregateReadingItsIdentity.class);

        // When
        EvaluationResult result = rule.evaluate(valid);

        // Then
        assertThat(result.hasViolation()).isFalse();
    }

    static Stream<Arguments> Rule_Accepts_Plain_Values_Identifiers_And_Aggregates() {
        return Stream.of(
                argumentSet("not identifiable",
                        VALUE_TYPES_MUST_NOT_BE_IDENTIFIABLE),
                argumentSet("not an entity or aggregate",
                        VALUE_TYPES_MUST_NOT_BE_ENTITIES_OR_AGGREGATES),
                argumentSet("no @Identity member",
                        VALUE_TYPES_MUST_NOT_DECLARE_IDENTITY),
                argumentSet("getId() reads the @Identity field",
                        GET_ID_MUST_READ_THE_IDENTITY_FIELD));
    }

    @ParameterizedTest
    @MethodSource
    void Rule_Accepts_Typed_Stereotypes_Holding_Entities_Ids_And_Associations(
            ArchRule rule) {

        // Given
        JavaClasses valid = new ClassFileImporter().importClasses(
                AnnotatedValue.class,
                TypedValue.class,
                TypedId.class,
                ValueHoldingIdsAndAssociations.class,
                TypedAggregateReadingItsIdentity.class,
                TypedAggregateHoldingEntities.class,
                TypedEntity.class,
                HybridEntity.class,
                HybridAggregate.class);

        // When
        EvaluationResult result = rule.evaluate(valid);

        // Then
        assertThat(result.hasViolation()).isFalse();
    }

    static Stream<Arguments> Rule_Accepts_Typed_Stereotypes_Holding_Entities_Ids_And_Associations() {
        return Stream.of(
                argumentSet("entities hold no aggregates",
                        ENTITIES_MUST_NOT_HOLD_AGGREGATES),
                argumentSet("values hold no entities or aggregates",
                        VALUE_TYPES_MUST_NOT_HOLD_ENTITIES_OR_AGGREGATES),
                argumentSet("@Entity is typed",
                        ENTITIES_MUST_BE_TYPED.allowEmptyShould(false)),
                argumentSet("@AggregateRoot is typed",
                        AGGREGATE_ROOTS_MUST_BE_TYPED.allowEmptyShould(false)));
    }

    @ParameterizedTest
    @MethodSource
    void Rule_Rejects(ArchRule rule, Class<?> fixture) {

        // Given
        JavaClasses invalid = new ClassFileImporter().importClasses(fixture);

        // When
        EvaluationResult result = rule.evaluate(invalid);

        // Then
        assertThat(result.hasViolation()).isTrue();
        assertThat(result.getFailureReport().getDetails())
                .anyMatch(detail -> detail.contains(fixture.getName()));
    }

    static Stream<Arguments> Rule_Rejects() {
        return Stream.of(
                argumentSet("identifiable typed value",
                        VALUE_TYPES_MUST_NOT_BE_IDENTIFIABLE,
                        IdentifiableValue.class),
                argumentSet("identifiable identifier",
                        VALUE_TYPES_MUST_NOT_BE_IDENTIFIABLE,
                        IdentifiableId.class),
                argumentSet("annotated value as typed aggregate",
                        VALUE_TYPES_MUST_NOT_BE_IDENTIFIABLE,
                        AnnotatedValueAsTypedAggregate.class),
                argumentSet("annotated value as @Entity",
                        VALUE_TYPES_MUST_NOT_BE_ENTITIES_OR_AGGREGATES,
                        AnnotatedValueAsEntity.class),
                argumentSet("typed value as @AggregateRoot",
                        VALUE_TYPES_MUST_NOT_BE_ENTITIES_OR_AGGREGATES,
                        TypedValueAsAnnotatedAggregate.class),
                argumentSet("@Identity field on annotated value",
                        VALUE_TYPES_MUST_NOT_DECLARE_IDENTITY,
                        ValueWithIdentityField.class),
                argumentSet("@Identity method on typed value",
                        VALUE_TYPES_MUST_NOT_DECLARE_IDENTITY,
                        ValueWithIdentityMethod.class),
                argumentSet("getId() returns another field",
                        GET_ID_MUST_READ_THE_IDENTITY_FIELD,
                        TypedAggregateReturningAnotherField.class),
                argumentSet("getId() returns a new value",
                        GET_ID_MUST_READ_THE_IDENTITY_FIELD,
                        TypedAggregateReturningNewValue.class),
                argumentSet("aggregate in Optional (E4)",
                        ENTITIES_MUST_NOT_HOLD_AGGREGATES,
                        TypedAggregateHoldingOptionalAggregate.class),
                argumentSet("aggregate as Map key",
                        ENTITIES_MUST_NOT_HOLD_AGGREGATES,
                        TypedAggregateHoldingAggregateAsMapKey.class),
                argumentSet("aggregate nested in Map value",
                        ENTITIES_MUST_NOT_HOLD_AGGREGATES,
                        TypedEntityHoldingNestedAggregates.class),
                argumentSet("typed aggregate in List of typed value (E5)",
                        VALUE_TYPES_MUST_NOT_HOLD_ENTITIES_OR_AGGREGATES,
                        ValueHoldingAggregates.class),
                argumentSet("typed entity in Optional of annotated value",
                        VALUE_TYPES_MUST_NOT_HOLD_ENTITIES_OR_AGGREGATES,
                        AnnotatedValueHoldingOptionalEntity.class),
                argumentSet("annotated aggregate in Set of identifier",
                        VALUE_TYPES_MUST_NOT_HOLD_ENTITIES_OR_AGGREGATES,
                        IdHoldingAnnotatedAggregates.class),
                argumentSet("@Entity only (E6)",
                        ENTITIES_MUST_BE_TYPED,
                        AnnotatedEntity.class),
                argumentSet("@AggregateRoot only",
                        AGGREGATE_ROOTS_MUST_BE_TYPED,
                        AnnotatedAggregate.class));
    }

    @ValueObject
    record AnnotatedValue(String value) {

    }

    record TypedValue(String value)
            implements org.jmolecules.ddd.types.ValueObject {

    }

    record TypedId(String id) implements Identifier {

    }

    @ValueObject
    record ValueReferencingId(TypedId id, String name) {

    }

    @AggregateRoot
    static final class AnnotatedAggregate {

        @Identity
        private TypedId id;
    }

    record IdentifiableValue(TypedId id)
            implements org.jmolecules.ddd.types.ValueObject,
            Identifiable<TypedId> {

        @Override
        public TypedId getId() {
            return id;
        }
    }

    record IdentifiableId(TypedId id)
            implements Identifier, Identifiable<TypedId> {

        @Override
        public TypedId getId() {
            return id;
        }
    }

    @ValueObject
    record AnnotatedValueAsTypedAggregate(TypedId id)
            implements org.jmolecules.ddd.types.AggregateRoot<AnnotatedValueAsTypedAggregate, TypedId> {

        @Override
        public TypedId getId() {
            return id;
        }
    }

    @Entity
    @ValueObject
    record AnnotatedValueAsEntity(@Identity TypedId id) {

    }

    @AggregateRoot
    record TypedValueAsAnnotatedAggregate(@Identity TypedId id)
            implements org.jmolecules.ddd.types.ValueObject {

    }

    @ValueObject
    static final class ValueWithIdentityField {

        @Identity
        private final TypedId id = new TypedId("id");
    }

    record ValueWithIdentityMethod(TypedId id)
            implements org.jmolecules.ddd.types.ValueObject {

        @Identity
        @Override
        public TypedId id() {
            return id;
        }
    }

    static final class TypedAggregateReadingItsIdentity
            implements org.jmolecules.ddd.types.AggregateRoot<TypedAggregateReadingItsIdentity, TypedId> {

        @Identity
        private final TypedId id = new TypedId("id");

        @Override
        public TypedId getId() {
            return id;
        }
    }

    static final class TypedAggregateReturningAnotherField
            implements org.jmolecules.ddd.types.AggregateRoot<TypedAggregateReturningAnotherField, TypedId> {

        @Identity
        private final TypedId id = new TypedId("id");

        private final TypedId otherId = new TypedId("other");

        @Override
        public TypedId getId() {
            return otherId;
        }
    }

    static final class TypedAggregateReturningNewValue
            implements org.jmolecules.ddd.types.AggregateRoot<TypedAggregateReturningNewValue, TypedId> {

        @Identity
        private final TypedId id = new TypedId("id");

        @Override
        public TypedId getId() {
            return new TypedId("new");
        }
    }

    static final class TypedEntity
            implements org.jmolecules.ddd.types.Entity<TypedAggregateHoldingEntities, TypedId> {

        private final TypedId id = new TypedId("entity");

        @Override
        public TypedId getId() {
            return id;
        }
    }

    static final class TypedAggregateHoldingEntities
            implements org.jmolecules.ddd.types.AggregateRoot<TypedAggregateHoldingEntities, TypedId> {

        private final TypedId id = new TypedId("id");

        private List<TypedEntity> entities;

        private Map<String, TypedEntity> entitiesByName;

        private Optional<TypedId> otherId;

        private List<Association<TypedAggregateReadingItsIdentity, TypedId>> others;

        @Override
        public TypedId getId() {
            return id;
        }
    }

    @Entity
    static final class HybridEntity
            implements org.jmolecules.ddd.types.Entity<TypedAggregateHoldingEntities, TypedId> {

        @Identity
        private final TypedId id = new TypedId("entity");

        @Override
        public TypedId getId() {
            return id;
        }
    }

    @AggregateRoot
    static final class HybridAggregate
            implements org.jmolecules.ddd.types.AggregateRoot<HybridAggregate, TypedId> {

        @Identity
        private final TypedId id = new TypedId("id");

        @Override
        public TypedId getId() {
            return id;
        }
    }

    record ValueHoldingIdsAndAssociations(
            List<TypedId> ids,
            List<Association<TypedAggregateReadingItsIdentity, TypedId>> aggregates)
            implements org.jmolecules.ddd.types.ValueObject {

    }

    static final class TypedAggregateHoldingOptionalAggregate
            implements org.jmolecules.ddd.types.AggregateRoot<TypedAggregateHoldingOptionalAggregate, TypedId> {

        private final TypedId id = new TypedId("id");

        private Optional<TypedAggregateReadingItsIdentity> other;

        @Override
        public TypedId getId() {
            return id;
        }
    }

    static final class TypedAggregateHoldingAggregateAsMapKey
            implements org.jmolecules.ddd.types.AggregateRoot<TypedAggregateHoldingAggregateAsMapKey, TypedId> {

        private final TypedId id = new TypedId("id");

        private Map<TypedAggregateReadingItsIdentity, String> others;

        @Override
        public TypedId getId() {
            return id;
        }
    }

    static final class TypedEntityHoldingNestedAggregates
            implements org.jmolecules.ddd.types.Entity<TypedAggregateHoldingEntities, TypedId> {

        private final TypedId id = new TypedId("entity");

        private Map<String, List<TypedAggregateReadingItsIdentity>> others;

        @Override
        public TypedId getId() {
            return id;
        }
    }

    record ValueHoldingAggregates(List<TypedAggregateReadingItsIdentity> aggregates)
            implements org.jmolecules.ddd.types.ValueObject {

    }

    @ValueObject
    record AnnotatedValueHoldingOptionalEntity(Optional<TypedEntity> entity) {

    }

    record IdHoldingAnnotatedAggregates(Set<AnnotatedAggregate> aggregates)
            implements Identifier {

    }

    @Entity
    static final class AnnotatedEntity {

        @Identity
        private final TypedId id = new TypedId("entity");
    }

}
