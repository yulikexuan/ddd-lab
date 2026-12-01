//: guru.ddd.identityaccess.domain.model.identity.Tenant.java

package guru.ddd.identityaccess.domain.model.identity;


import static guru.ddd.common.util.AssertionConcern.assertArgumentLength;
import static guru.ddd.common.util.AssertionConcern.assertArgumentNotEmpty;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import lombok.EqualsAndHashCode;
import lombok.NonNull;
import lombok.ToString;
import org.jmolecules.ddd.annotation.Identity;
import org.jmolecules.ddd.types.AggregateRoot;
import org.jmolecules.event.types.DomainEvent;


@ToString
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public final class Tenant implements AggregateRoot<Tenant,TenantId> {

    @Identity
    @EqualsAndHashCode.Include
    private final TenantId id;

    private String name;

    private boolean active;

    private final List<DomainEvent> domainEvents = new ArrayList<>();

    public Tenant(@NonNull TenantId id, @NonNull String name, boolean active) {
        this.id = id;
        this.name(name);
        this.active = active;
    }

    public static Tenant provision(@NonNull TenantId id, @NonNull String name) {

        final var tenant = new Tenant(id, name, true);
        tenant.domainEvents.addLast(new TenantProvisioned(id, tenant.name, Instant.now()));
        return tenant;
    }

    public List<DomainEvent> domainEvents() {
        return List.copyOf(domainEvents);
    }

    public void clearDomainEvents() {
        this.domainEvents.clear();
    }

    @Override
    public TenantId getId() {
        return id;
    }

    public String name() {
        return name;
    }

    private void name(String name) {
        assertArgumentNotEmpty(name, "The tenant name is required.");
        assertArgumentLength(name, 1, 100,
                "The name must be 100 characters or less.");
        this.name = name.trim();
    }

    public boolean isActive() {
        return this.active;
    }

    public void activate() {
        if (this.isActive()) {
            return;
        }
        this.active = true;
    }

    public void deactivate() {
        if (!this.isActive()) {
            return;
        }
        this.active = false;
    }

}