//: guru.ddd.agilepm.domain.model.product.backlogitem.BacklogItemTest.java

package guru.ddd.agilepm.domain.model.product.backlogitem;


import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import guru.ddd.agilepm.domain.model.product.ProductId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;


@DisplayName("BacklogItem Test - ")
@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
class BacklogItemTest {

    private static final String HUNDRED_CHARS = "a".repeat(100);

    private static BacklogItemId newBacklogItemId() {
        return BacklogItemId.of(UUID.randomUUID());
    }

    private static ProductId newProductId() {
        return ProductId.of(UUID.randomUUID());
    }

    private static TaskId newTaskId() {
        return TaskId.of(UUID.randomUUID());
    }

    private static BacklogItem newBacklogItem() {
        return BacklogItem.create(newBacklogItemId(), newProductId(), "Sign in");
    }

    @Nested
    @DisplayName("AggregateRoot contract: equality by getId() only - ")
    class Equality_By_Identity {

        @Test
        void Exposes_The_Identity_And_The_Product_It_Was_Created_With() {

            // Given
            BacklogItemId id = newBacklogItemId();
            ProductId productId = newProductId();

            // When
            BacklogItem item = BacklogItem.create(id, productId, "Sign in");

            // Then
            assertThat(item.getId()).isSameAs(id);
            assertThat(item.productId()).isEqualTo(productId);
        }

        @Test
        void Same_Identity_Means_Same_BacklogItem_Even_When_State_Differs() {

            // Given
            BacklogItemId id = newBacklogItemId();

            // When
            BacklogItem one = BacklogItem.create(id, newProductId(), "Sign in");
            BacklogItem other = BacklogItem.create(id, newProductId(), "Sign out");

            // Then
            assertThat(one).isEqualTo(other).hasSameHashCodeAs(other);
        }

        @Test
        void Different_Identity_Means_Different_BacklogItem_Even_When_State_Matches() {

            // Given
            ProductId productId = newProductId();

            // When
            BacklogItem one = BacklogItem.create(newBacklogItemId(),
                    productId,
                    "Sign in");
            BacklogItem other = BacklogItem.create(newBacklogItemId(),
                    productId,
                    "Sign in");

            // Then
            assertThat(one).isNotEqualTo(other);
        }

    }

    @Nested
    @DisplayName("AggregateRoot contract: guards its invariants - ")
    class Invariants {

        @Test
        void Trims_The_Summary() {

            // When
            BacklogItem item = BacklogItem.create(newBacklogItemId(),
                    newProductId(),
                    "  Sign in  ");

            // Then
            assertThat(item.summary()).isEqualTo("Sign in");
        }

        @Test
        void Accepts_A_Summary_Of_Exactly_100_Characters() {

            // When
            BacklogItem item = BacklogItem.create(newBacklogItemId(),
                    newProductId(),
                    HUNDRED_CHARS);

            // Then
            assertThat(item.summary()).isEqualTo(HUNDRED_CHARS);
        }

        @Test
        void Rejects_A_Summary_Longer_Than_100_Characters() {

            // When / Then
            assertThatIllegalArgumentException()
                    .isThrownBy(() -> BacklogItem.create(newBacklogItemId(),
                            newProductId(),
                            HUNDRED_CHARS + "a"))
                    .withMessage("The summary must be 100 characters or less.");
        }

        @ParameterizedTest
        @ValueSource(strings = { "", " ", "\t\n" })
        void Rejects_A_Blank_Summary(String blank) {

            // When / Then
            assertThatIllegalArgumentException()
                    .isThrownBy(() -> BacklogItem.create(newBacklogItemId(),
                            newProductId(),
                            blank))
                    .withMessage("The summary is required.");
        }

        @Test
        void Rejects_Missing_Arguments() {

            // When / Then
            assertThatNullPointerException().isThrownBy(
                    () -> BacklogItem.create(null, newProductId(), "Sign in"));
            assertThatNullPointerException().isThrownBy(
                    () -> BacklogItem.create(newBacklogItemId(), null, "Sign in"));
            assertThatNullPointerException().isThrownBy(
                    () -> BacklogItem.create(newBacklogItemId(),
                            newProductId(),
                            null));
        }

    }

    @Nested
    @DisplayName("Tasks live inside the aggregate and change only through the root - ")
    class Tasks {

        @Test
        void A_New_BacklogItem_Has_No_Tasks() {

            // When
            BacklogItem item = newBacklogItem();

            // Then
            assertThat(item.allTasks()).isEmpty();
        }

        @Test
        void Defining_Tasks_Adds_Them_In_Order() {

            // Given
            BacklogItem item = newBacklogItem();
            TaskId designId = newTaskId();

            // When
            Task design = item.defineTask(designId, "  Design  ");
            Task build = item.defineTask(newTaskId(), "Build");

            // Then
            assertThat(design.getId()).isSameAs(designId);
            assertThat(design.name()).isEqualTo("Design");
            assertThat(item.allTasks()).containsExactly(design, build);
        }

        @Test
        void Rejects_A_Task_Id_That_Is_Already_Defined() {

            // Given
            BacklogItem item = newBacklogItem();
            final TaskId taskId = newTaskId();
            item.defineTask(taskId, "Design");

            // When / Then
            assertThatIllegalArgumentException()
                    .isThrownBy(() -> item.defineTask(taskId, "Build"))
                    .withMessage("The task already exists.");
            assertThat(item.allTasks()).hasSize(1);
        }

        @Test
        void Renaming_A_Task_Keeps_Its_Identity() {

            // Given
            BacklogItem item = newBacklogItem();
            TaskId taskId = newTaskId();
            Task before = item.defineTask(taskId, "Design");

            // When
            item.renameTask(taskId, "  Design the schema  ");

            // Then
            assertThat(item.allTasks()).singleElement()
                    .isEqualTo(before)
                    .extracting(Task::name)
                    .isEqualTo("Design the schema");
        }

        @Test
        void Rejects_Renaming_An_Unknown_Task() {

            // Given
            BacklogItem item = newBacklogItem();

            // When / Then
            assertThatIllegalArgumentException()
                    .isThrownBy(() -> item.renameTask(newTaskId(), "Design"))
                    .withMessage("The task does not exist.");
        }

        @Test
        void Tasks_Cannot_Be_Changed_From_Outside() {

            // Given
            BacklogItem item = newBacklogItem();
            Task task = item.defineTask(newTaskId(), "Design");
            List<Task> tasks = item.allTasks();

            // When / Then
            assertThatThrownBy(() -> tasks.add(task))
                    .isInstanceOf(UnsupportedOperationException.class);
            assertThatThrownBy(tasks::clear)
                    .isInstanceOf(UnsupportedOperationException.class);
        }

        @Test
        void Tasks_With_The_Same_Identity_Are_Equal() {

            // Given
            TaskId taskId = newTaskId();

            // When
            Task one = newBacklogItem().defineTask(taskId, "Design");
            Task other = newBacklogItem().defineTask(taskId, "Build");

            // Then
            assertThat(one).isEqualTo(other).hasSameHashCodeAs(other);
        }

        @Test
        void Rejects_A_Task_Name_Longer_Than_100_Characters() {

            // Given
            BacklogItem item = newBacklogItem();
            TaskId taskId = newTaskId();
            item.defineTask(taskId, "Design");

            // When / Then
            assertThatIllegalArgumentException()
                    .isThrownBy(() -> item.defineTask(newTaskId(),
                            HUNDRED_CHARS + "a"))
                    .withMessage("The task name must be 100 characters or less.");
            assertThatIllegalArgumentException()
                    .isThrownBy(() -> item.renameTask(taskId,
                            HUNDRED_CHARS + "a"))
                    .withMessage("The task name must be 100 characters or less.");
        }

        @ParameterizedTest
        @ValueSource(strings = { "", " ", "\t\n" })
        void Rejects_A_Blank_Task_Name(String blank) {

            // Given
            BacklogItem item = newBacklogItem();
            TaskId taskId = newTaskId();
            item.defineTask(taskId, "Design");

            // When / Then
            assertThatIllegalArgumentException()
                    .isThrownBy(() -> item.defineTask(newTaskId(), blank))
                    .withMessage("The task name is required.");
            assertThatIllegalArgumentException()
                    .isThrownBy(() -> item.renameTask(taskId, blank))
                    .withMessage("The task name is required.");
        }

        @Test
        void Rejects_Missing_Task_Arguments() {

            // Given
            BacklogItem item = newBacklogItem();

            // When / Then
            assertThatNullPointerException()
                    .isThrownBy(() -> item.defineTask(null, "Design"));
            assertThatNullPointerException()
                    .isThrownBy(() -> item.defineTask(newTaskId(), null));
        }

    }

}
