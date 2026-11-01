//: guru.ddd.DddRulesTest.java

package guru.ddd;


import static guru.ddd.DddRules.GET_ID_MUST_READ_THE_IDENTITY_FIELD;
import static guru.ddd.DddRules.VALUE_TYPES_MUST_NOT_BE_ENTITIES_OR_AGGREGATES;
import static guru.ddd.DddRules.VALUE_TYPES_MUST_NOT_BE_IDENTIFIABLE;
import static guru.ddd.DddRules.VALUE_TYPES_MUST_NOT_DECLARE_IDENTITY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import java.util.stream.Stream;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.EvaluationResult;
import org.jmolecules.ddd.annotation.AggregateRoot;
import org.jmolecules.ddd.annotation.Entity;
import org.jmolecules.ddd.annotation.Identity;
import org.jmolecules.ddd.annotation.ValueObject;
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
                        TypedAggregateReturningNewValue.class));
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

}
