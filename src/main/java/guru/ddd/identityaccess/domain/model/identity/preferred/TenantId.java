//: guru.ddd.identityaccess.domain.model.identity.preferred.TenantId.java

package guru.ddd.identityaccess.domain.model.identity.preferred;


import java.util.UUID;

import guru.ddd.common.domain.model.IdentitySpec;
import lombok.NonNull;
import org.jmolecules.ddd.types.Identifier;
import org.jmolecules.ddd.types.ValueObject;
import org.jspecify.annotations.NullMarked;


@NullMarked
public record TenantId(@NonNull String id)
        implements IdentitySpec, Identifier, ValueObject {

    public static TenantId of(@NonNull UUID id) {
        return new TenantId(id.toString());
    }

    public TenantId {
        if (!UUID_FORMAT.matcher(id).matches()) {
            throw new IllegalArgumentException("The id has an invalid format.");
        }
    }

}