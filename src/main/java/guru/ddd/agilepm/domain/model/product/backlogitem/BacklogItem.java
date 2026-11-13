//: guru.ddd.agilepm.domain.model.product.backlogitem.BacklogItem.java

package guru.ddd.agilepm.domain.model.product.backlogitem;


import static guru.ddd.common.util.AssertionConcern.assertArgumentLength;
import static guru.ddd.common.util.AssertionConcern.assertArgumentNotEmpty;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import guru.ddd.agilepm.domain.model.product.ProductId;
import lombok.EqualsAndHashCode;
import lombok.NonNull;
import lombok.ToString;
import org.jmolecules.ddd.annotation.Identity;
import org.jmolecules.ddd.types.AggregateRoot;
import org.jspecify.annotations.Nullable;


@ToString
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public final class BacklogItem implements AggregateRoot<BacklogItem, BacklogItemId> {

    @Identity
    @EqualsAndHashCode.Include
    private final BacklogItemId id;

    private ProductId productId;

    private String summary;

    private List<Task> tasks = new ArrayList<>();

    private BacklogItem(BacklogItemId id, ProductId productId, String summary) {
        this.id = id;
        this.productId = productId;
        this.summary = summary;
    }

    public static BacklogItem create(
            @NonNull BacklogItemId id,
            @NonNull ProductId productId,
            @NonNull String summary) {

        summary = summary.trim();

        assertArgumentNotEmpty(summary, "The summary is required.");
        assertArgumentLength(summary, 1, 100,
                "The summary must be 100 characters or less.");

        return new BacklogItem(id, productId, summary);
    }

    public BacklogItemId id() {
        return id;
    }

    public BacklogItemId getId() {
        return id;
    }

    public ProductId productId() {
        return productId;
    }

    public String summary() {
        return summary;
    }

    public List<Task> allTasks() {
        return List.copyOf(tasks);
    }

    public Task defineTask(@NonNull TaskId taskId, @NonNull String name) {

        final Task task = Task.create(taskId, name);
        if (this.tasks.contains(task)) {
            throw new IllegalArgumentException("The task already exists.");
        }
        this.tasks.add(task);
        return task;
    }

    public void renameTask(@NonNull TaskId aTaskId, @NonNull String newTaskName) {

            final Task task = this.task(aTaskId);

            if (task == null) {
                throw new IllegalArgumentException("The task does not exist.");
            }

            task.rename(newTaskName);
    }

    public @Nullable Task task(@NonNull TaskId aTaskId) {
        return this.tasks.stream().filter(t -> aTaskId.equals(t.getId()))
                .findAny()
                .orElse(null);
    }

}
