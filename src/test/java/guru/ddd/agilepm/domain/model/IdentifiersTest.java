//: guru.ddd.agilepm.domain.model.IdentifiersTest.java

package guru.ddd.agilepm.domain.model;


import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Stream;

import guru.ddd.agilepm.domain.model.product.ProductId;
import guru.ddd.agilepm.domain.model.product.backlogitem.BacklogItemId;
import guru.ddd.agilepm.domain.model.product.backlogitem.TaskId;
import guru.ddd.common.domain.model.IdentitySpec;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.Arguments.ArgumentSet;
import org.junit.jupiter.params.provider.MethodSource;


@DisplayName("Agile PM Identifiers Test - ")
@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
class IdentifiersTest {

    private static final List<String> NON_CANONICAL = List.of(
            "",
            " ",
            "not-a-uuid",
            "123e4567e89b12d3a456426614174000",
            "123e4567-e89b-12d3-a456-42661417400g",
            " 123e4567-e89b-12d3-a456-426614174000");

    private record IdType(
            Function<String, IdentitySpec> fromString,
            Function<UUID, IdentitySpec> fromUuid) {

    }

    static Stream<ArgumentSet> idTypes() {
        return Stream.of(
                argumentSet("ProductId",
                        new IdType(ProductId::new, ProductId::of)),
                argumentSet("BacklogItemId",
                        new IdType(BacklogItemId::new, BacklogItemId::of)),
                argumentSet("TaskId",
                        new IdType(TaskId::new, TaskId::of)));
    }

    @ParameterizedTest
    @MethodSource("idTypes")
    void of_Keeps_The_Uuid_As_Its_Id(IdType type) {

        // Given
        UUID uuid = UUID.randomUUID();

        // When
        IdentitySpec id = type.fromUuid().apply(uuid);

        // Then
        assertThat(id.id()).isEqualTo(uuid.toString());
    }

    @ParameterizedTest
    @MethodSource("idTypes")
    void accepts_A_Canonical_Uuid_In_Any_Case(IdType type) {

        // Given
        String upper = "123E4567-E89B-12D3-A456-426614174000";

        // When
        IdentitySpec id = type.fromString().apply(upper);

        // Then
        assertThat(id.id()).isEqualTo(upper);
    }

    @ParameterizedTest
    @MethodSource("idTypes")
    void two_Ids_With_The_Same_Value_Are_Equal(IdType type) {

        // Given
        UUID uuid = UUID.randomUUID();

        // When
        IdentitySpec one = type.fromUuid().apply(uuid);
        IdentitySpec other = type.fromString().apply(uuid.toString());

        // Then
        assertThat(one).isNotSameAs(other)
                .isEqualTo(other)
                .hasSameHashCodeAs(other);
    }

    @ParameterizedTest
    @MethodSource
    void rejects_A_Non_Canonical_Uuid(IdType type, String value) {

        // When / Then
        assertThatIllegalArgumentException()
                .isThrownBy(() -> type.fromString().apply(value));
    }

    static Stream<Arguments> rejects_A_Non_Canonical_Uuid() {
        return idTypes().flatMap(type -> NON_CANONICAL.stream()
                .map(value -> argumentSet(
                        "%s \"%s\"".formatted(type.getName(), value),
                        type.get()[0],
                        value)));
    }

    @ParameterizedTest
    @MethodSource("idTypes")
    void rejects_Null(IdType type) {

        // When / Then
        assertThatNullPointerException()
                .isThrownBy(() -> type.fromString().apply(null));
        assertThatNullPointerException()
                .isThrownBy(() -> type.fromUuid().apply(null));
    }

}
