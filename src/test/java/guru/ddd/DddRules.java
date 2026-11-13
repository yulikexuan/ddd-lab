//: guru.ddd.DddRules.java

package guru.ddd;


import static com.tngtech.archunit.core.domain.JavaClass.Predicates.assignableTo;
import static com.tngtech.archunit.core.domain.properties.CanBeAnnotated.Predicates.metaAnnotatedWith;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.fields;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noMembers;

import java.util.List;
import java.util.stream.Stream;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaField;
import com.tngtech.archunit.core.domain.JavaFieldAccess;
import com.tngtech.archunit.core.domain.JavaGenericArrayType;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.JavaParameterizedType;
import com.tngtech.archunit.core.domain.JavaType;
import com.tngtech.archunit.core.domain.JavaWildcardType;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import org.jmolecules.ddd.annotation.AggregateRoot;
import org.jmolecules.ddd.annotation.Entity;
import org.jmolecules.ddd.annotation.Identity;
import org.jmolecules.ddd.annotation.ValueObject;
import org.jmolecules.ddd.types.Association;
import org.jmolecules.ddd.types.Identifiable;
import org.jmolecules.ddd.types.Identifier;


public final class DddRules {

    private static final DescribedPredicate<JavaClass> VALUE_TYPES =
            assignableTo(org.jmolecules.ddd.types.ValueObject.class)
                    .or(assignableTo(Identifier.class))
                    .or(metaAnnotatedWith(ValueObject.class))
                    .as("value objects or identifiers");

    private static final DescribedPredicate<JavaClass> ENTITIES_OR_AGGREGATES =
            assignableTo(org.jmolecules.ddd.types.Entity.class)
                    .or(metaAnnotatedWith(Entity.class))
                    .as("entities or aggregates");

    private static final DescribedPredicate<JavaClass> AGGREGATES =
            assignableTo(org.jmolecules.ddd.types.AggregateRoot.class)
                    .or(metaAnnotatedWith(AggregateRoot.class))
                    .as("aggregate roots");

    private static final DescribedPredicate<JavaClass> DECLARE_AN_IDENTITY_FIELD =
            DescribedPredicate.describe("declare an @Identity field",
                    type -> !identityFields(type).isEmpty());

    @ArchTest
    public static final ArchRule VALUE_TYPES_MUST_NOT_BE_IDENTIFIABLE = noClasses()
            .that(VALUE_TYPES)
            .should()
            .beAssignableTo(Identifiable.class) // Entity, AggregateRoot, and Association
            .because("a value is defined by its attributes, not by an identity.");

    @ArchTest
    public static final ArchRule VALUE_TYPES_MUST_NOT_BE_ENTITIES_OR_AGGREGATES = noClasses()
            .that(VALUE_TYPES)
            .should()
            .beMetaAnnotatedWith(Entity.class)
            .because(
                    "a type is either a value or an entity (@AggregateRoot is an @Entity).");

    @ArchTest
    public static final ArchRule VALUE_TYPES_MUST_NOT_DECLARE_IDENTITY = noMembers()
            .that()
            .areDeclaredInClassesThat(VALUE_TYPES)
            .should()
            .beMetaAnnotatedWith(Identity.class)
            .because("a value is defined by its attributes, not by an identity.");

    @ArchTest
    public static final ArchRule GET_ID_MUST_READ_THE_IDENTITY_FIELD = classes()
            .that()
            .areAssignableTo(Identifiable.class)
            .and(DECLARE_AN_IDENTITY_FIELD)
            .should(readTheirIdentityFieldInGetId())
            .because("getId() and @Identity declare the same identity twice and must not drift apart.")
            .allowEmptyShould(true);

    @ArchTest
    public static final ArchRule ENTITIES_MUST_NOT_HOLD_AGGREGATES = fields()
            .that()
            .areDeclaredInClassesThat(ENTITIES_OR_AGGREGATES)
            .should(notReferTo(AGGREGATES))
            .because("an aggregate refers to another aggregate by its id or an Association, however wrapped.");

    @ArchTest
    public static final ArchRule VALUE_TYPES_MUST_NOT_HOLD_ENTITIES_OR_AGGREGATES = fields()
            .that()
            .areDeclaredInClassesThat(VALUE_TYPES)
            .should(notReferTo(ENTITIES_OR_AGGREGATES))
            .because("a value holds values and ids, never an entity or aggregate, however wrapped.");

    @ArchTest
    public static final ArchRule ENTITIES_MUST_BE_TYPED = classes()
            .that()
            .areAnnotatedWith(Entity.class)
            .should()
            .beAssignableTo(org.jmolecules.ddd.types.Entity.class)
            .because("only Entity<A, ID> names its aggregate; jMolecules' rule 1 skips @Entity alone (jmolecules#65).")
            .allowEmptyShould(true);

    @ArchTest
    public static final ArchRule AGGREGATE_ROOTS_MUST_BE_TYPED = classes()
            .that()
            .areAnnotatedWith(AggregateRoot.class)
            .and()
            // J1 comparison forms, annotation-only by design
            .resideOutsideOfPackages(
                    "guru.ddd.identityaccess.domain.model.identity.annotated..",
                    "guru.ddd.identityaccess.domain.model.identity.hybrid..")
            .should()
            .beAssignableTo(org.jmolecules.ddd.types.AggregateRoot.class)
            .because("typed roots get javac checks on getId() and generic bounds, and typed entities need them.")
            .allowEmptyShould(true);

    private DddRules() {
    }

    private static ArchCondition<JavaField> notReferTo(DescribedPredicate<JavaClass> targets) {
        return new ArchCondition<>("not refer to " + targets.getDescription()) {
            @Override
            public void check(JavaField field, ConditionEvents events) {
                referencedTypes(field.getType())
                        .filter(targets)
                        .distinct()
                        .forEach(target -> events.add(SimpleConditionEvent.violated(
                                field,
                                String.format("Field <%s> refers to <%s>",
                                        field.getFullName(),
                                        target.getName()))));
            }
        };
    }

    private static Stream<JavaClass> referencedTypes(JavaType type) {
        return switch (type) {
            case JavaClass raw when raw.isArray() ->
                    referencedTypes(raw.getBaseComponentType());
            case JavaClass raw -> Stream.of(raw);
            case JavaParameterizedType generic when generic.toErasure()
                    .isAssignableTo(Association.class) ->
                    Stream.of(generic.toErasure());
            case JavaParameterizedType generic -> Stream.concat(
                    Stream.of(generic.toErasure()),
                    generic.getActualTypeArguments()
                            .stream()
                            .flatMap(DddRules::referencedTypes));
            case JavaWildcardType wildcard -> Stream.concat(
                            wildcard.getUpperBounds().stream(),
                            wildcard.getLowerBounds().stream())
                    .flatMap(DddRules::referencedTypes);
            case JavaGenericArrayType array ->
                    referencedTypes(array.getComponentType());
            default -> Stream.of(type.toErasure());
        };
    }

    private static ArchCondition<JavaClass> readTheirIdentityFieldInGetId() {
        return new ArchCondition<>("read their @Identity field in getId()") {
            @Override
            public void check(JavaClass type, ConditionEvents events) {
                for (JavaField field : identityFields(type)) {
                    boolean read = declaredGetId(type)
                            .flatMap(method -> method.getFieldAccesses()
                                    .stream())
                            .filter(access -> access.getAccessType()
                                    == JavaFieldAccess.AccessType.GET)
                            .flatMap(access -> access.getTarget()
                                    .resolveMember()
                                    .stream())
                            .anyMatch(field::equals);
                    events.add(new SimpleConditionEvent(type, read,
                            String.format("%s: getId() %s @Identity field <%s>",
                                    type.getName(),
                                    read ? "reads" : "does not read",
                                    field.getName())));
                }
            }
        };
    }

    private static List<JavaField> identityFields(JavaClass type) {
        return type.getFields().stream()
                .filter(field -> field.isMetaAnnotatedWith(Identity.class))
                .toList();
    }

    private static Stream<JavaMethod> declaredGetId(JavaClass type) {
        return type.getMethods().stream()
                .filter(method -> method.getName().equals("getId"))
                .filter(method -> method.getRawParameterTypes().isEmpty());
    }

}
