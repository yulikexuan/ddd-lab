//: guru.ddd.identityaccess.domain.model.identity.TenantProvisioned.java

package guru.ddd.identityaccess.domain.model.identity;


import java.time.Instant;

import lombok.NonNull;
import org.jmolecules.architecture.hexagonal.Port;
import org.jmolecules.event.types.DomainEvent;
import org.jspecify.annotations.NullMarked;
import org.springframework.modulith.NamedInterface;


@Port
@NullMarked
@NamedInterface("identity")
public record TenantProvisioned(
        @NonNull TenantId tenantId,
        @NonNull String name,
        @NonNull Instant occurredOn) implements DomainEvent {
}
