//: guru.ddd.agilepm.domain.model.product.backlogitem.TaskId.java

package guru.ddd.agilepm.domain.model.product.backlogitem;


import java.util.UUID;

import guru.ddd.common.domain.model.IdentitySpec;
import org.jmolecules.ddd.types.Identifier;
import org.jmolecules.ddd.types.ValueObject;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.NullMarked;


@NullMarked
public record TaskId(@NonNull String id)
        implements IdentitySpec, Identifier, ValueObject {

    public static TaskId of(@NonNull UUID id) {
        return new TaskId(id.toString());
    }

    public TaskId {
        if (!UUID_FORMAT.matcher(id).matches()) {
            throw new IllegalArgumentException("The id has an invalid format.");
        }
    }

}
