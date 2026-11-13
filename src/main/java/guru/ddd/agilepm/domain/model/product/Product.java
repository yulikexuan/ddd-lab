//: guru.ddd.agilepm.domain.model.product.Product.java

package guru.ddd.agilepm.domain.model.product;


import static guru.ddd.common.util.AssertionConcern.assertArgumentLength;
import static guru.ddd.common.util.AssertionConcern.assertArgumentNotEmpty;

import java.util.List;

import guru.ddd.agilepm.domain.model.product.backlogitem.Task;
import lombok.EqualsAndHashCode;
import lombok.NonNull;
import lombok.ToString;
import org.jmolecules.ddd.annotation.Identity;
import org.jmolecules.ddd.types.AggregateRoot;


@ToString
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public final class Product implements AggregateRoot<Product, ProductId> {

    @Identity
    @EqualsAndHashCode.Include
    private final ProductId id;

    private String name;

    // E7
    // private List<Task> tasks;

    private Product(@NonNull ProductId id, @NonNull String name) {
        this.id = id;
        this.name = name;
    }

    public static Product of(@NonNull ProductId id, @NonNull String name) {

        name = name.trim();

        assertArgumentNotEmpty(name, "The product name is required.");
        assertArgumentLength(name, 1, 100,
                "The product name must be 100 characters or less.");

        return new Product(id, name);
    }

    public ProductId getId() {
        return id;
    }

    public String name() {
        return name;
    }

}
