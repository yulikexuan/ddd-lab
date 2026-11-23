//: guru.ddd.identityaccess.port.adapter.persistence.InMemoryTenantRepository.java

package guru.ddd.identityaccess.port.adapter.persistence;


import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import guru.ddd.identityaccess.domain.model.identity.Tenant;
import guru.ddd.identityaccess.domain.model.identity.TenantId;
import guru.ddd.identityaccess.domain.model.identity.TenantRepository;
import lombok.NonNull;
import org.jspecify.annotations.NullMarked;


@NullMarked
public final class InMemoryTenantRepository implements TenantRepository {

    private final ConcurrentHashMap<TenantId, Tenant> tenants;

    public InMemoryTenantRepository() {
        tenants = new ConcurrentHashMap<>();
    }

    @Override
    public TenantId nextIdentity() {
        return TenantId.of(UUID.randomUUID());
    }

    @Override
    public void save(@NonNull Tenant tenant) {
        tenants.put(tenant.getId(), tenant);
    }

    @Override
    public Optional<Tenant> tenantOfId(@NonNull TenantId tenantId) {
        return Optional.ofNullable(tenants.get(tenantId));
    }

}
