//: guru.ddd.agilepm.domain.model.product.backlogitem.Task.java

package guru.ddd.agilepm.domain.model.product.backlogitem;


import static guru.ddd.common.util.AssertionConcern.assertArgumentLength;
import static guru.ddd.common.util.AssertionConcern.assertArgumentNotEmpty;

import lombok.EqualsAndHashCode;
import lombok.NonNull;
import lombok.ToString;
import org.jmolecules.ddd.annotation.Identity;
import org.jmolecules.ddd.types.Entity;
import org.jspecify.annotations.Nullable;


@ToString
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public final class Task implements Entity<BacklogItem, TaskId> {

    @Identity
    @EqualsAndHashCode.Include
    private final TaskId id;

    private EstimationLogEntry logEntry;

    private String name;

    private Task(@NonNull TaskId id, @NonNull String name) {
        this.id = id;
        this.name = name;
    }

    static Task create(@NonNull TaskId id, @NonNull String name) {
        return new Task(id, validateName(name));
    }

    public TaskId taskId() {
        return this.id;
    }

    @Override
    public TaskId getId() {
        return this.id;
    }

    public String name() {
        return name;
    }

    void rename(@NonNull String newName) {
        this.name = validateName(newName);
    }

    static String validateName(@NonNull String name) {
        name = name.trim();
        assertArgumentNotEmpty(name, "The task name is required.");
        assertArgumentLength(name, 1, 100,
                "The task name must be 100 characters or less.");
        return name;
    }

}
