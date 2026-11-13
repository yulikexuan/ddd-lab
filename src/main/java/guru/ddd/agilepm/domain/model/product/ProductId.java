//: guru.ddd.agilepm.domain.model.product.ProductId.java

package guru.ddd.agilepm.domain.model.product;


import java.util.UUID;

import guru.ddd.common.domain.model.IdentitySpec;
import lombok.NonNull;
import org.jmolecules.ddd.types.Identifier;
import org.jmolecules.ddd.types.ValueObject;
import org.jspecify.annotations.NullMarked;


@NullMarked
public record ProductId(@NonNull String id)
        implements IdentitySpec, Identifier, ValueObject {

    public static ProductId of(@NonNull UUID id) {
        return new ProductId(id.toString());
    }

    public ProductId {
        if (!UUID_FORMAT.matcher(id).matches()) {
            throw new IllegalArgumentException("The id has an invalid format.");
        }
    }
}
