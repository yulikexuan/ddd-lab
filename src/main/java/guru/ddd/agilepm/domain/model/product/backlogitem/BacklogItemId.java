//: guru.ddd.agilepm.domain.model.product.backlogitem.BacklogItemId.java

package guru.ddd.agilepm.domain.model.product.backlogitem;


import java.util.UUID;

import guru.ddd.common.domain.model.IdentitySpec;
import lombok.NonNull;
import org.jmolecules.ddd.types.Identifier;
import org.jmolecules.ddd.types.ValueObject;
import org.jspecify.annotations.NullMarked;


@NullMarked
public record BacklogItemId(@NonNull String id)
        implements IdentitySpec, Identifier, ValueObject {

    public static BacklogItemId of(@NonNull UUID id) {
        return new BacklogItemId(id.toString());
    }

    public BacklogItemId {
        if (!UUID_FORMAT.matcher(id).matches()) {
            throw new IllegalArgumentException("The id has an invalid format.");
        }
    }

}
