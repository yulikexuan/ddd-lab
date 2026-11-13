//: guru.ddd.agilepm.domain.model.product.ProductTest.java

package guru.ddd.agilepm.domain.model.product;


import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;


@DisplayName("Product Test - ")
@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
class ProductTest {

    private static final String HUNDRED_CHARS = "a".repeat(100);

    private static ProductId newProductId() {
        return ProductId.of(UUID.randomUUID());
    }

    @Nested
    @DisplayName("AggregateRoot contract: equality by getId() only - ")
    class Equality_By_Identity {

        @Test
        void Exposes_The_Identity_It_Was_Created_With() {

            // Given
            ProductId id = newProductId();

            // When
            Product product = Product.of(id, "Scrum Board");

            // Then
            assertThat(product.getId()).isSameAs(id);
        }

        @Test
        void Same_Identity_Means_Same_Product_Even_When_State_Differs() {

            // Given
            ProductId id = newProductId();

            // When
            Product one = Product.of(id, "Scrum Board");
            Product other = Product.of(id, "Kanban Board");

            // Then
            assertThat(one).isEqualTo(other).hasSameHashCodeAs(other);
        }

        @Test
        void Different_Identity_Means_Different_Product_Even_When_State_Matches() {

            // When
            Product one = Product.of(newProductId(), "Scrum Board");
            Product other = Product.of(newProductId(), "Scrum Board");

            // Then
            assertThat(one).isNotEqualTo(other);
        }

    }

    @Nested
    @DisplayName("AggregateRoot contract: guards its invariants - ")
    class Invariants {

        @Test
        void Trims_The_Name() {

            // When
            Product product = Product.of(newProductId(), "  Scrum Board  ");

            // Then
            assertThat(product.name()).isEqualTo("Scrum Board");
        }

        @Test
        void Accepts_A_Name_Of_Exactly_100_Characters() {

            // When
            Product product = Product.of(newProductId(),
                    " " + HUNDRED_CHARS + " ");

            // Then
            assertThat(product.name()).isEqualTo(HUNDRED_CHARS);
        }

        @Test
        void Rejects_A_Name_Longer_Than_100_Characters() {

            // When / Then
            assertThatIllegalArgumentException()
                    .isThrownBy(() -> Product.of(newProductId(),
                            HUNDRED_CHARS + "a"))
                    .withMessage(
                            "The product name must be 100 characters or less.");
        }

        @ParameterizedTest
        @ValueSource(strings = { "", " ", "\t\n" })
        void Rejects_A_Blank_Name(String blank) {

            // When / Then
            assertThatIllegalArgumentException()
                    .isThrownBy(() -> Product.of(newProductId(), blank))
                    .withMessage("The product name is required.");
        }

        @Test
        void Rejects_A_Missing_Identity() {

            // When / Then
            assertThatNullPointerException()
                    .isThrownBy(() -> Product.of(null, "Scrum Board"));
        }

        @Test
        void Rejects_A_Null_Name() {

            // When / Then
            assertThatNullPointerException()
                    .isThrownBy(() -> Product.of(newProductId(), null));
        }

    }

}
