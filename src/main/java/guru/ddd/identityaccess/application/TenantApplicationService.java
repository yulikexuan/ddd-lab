//: guru.ddd.identityaccess.application.TenantApplicationService.java

package guru.ddd.identityaccess.application;


import java.util.Optional;

import guru.ddd.identityaccess.domain.model.identity.Tenant;
import guru.ddd.identityaccess.domain.model.identity.TenantId;
import guru.ddd.identityaccess.domain.model.identity.TenantRepository;
import lombok.NonNull;
import org.jspecify.annotations.NullMarked;


@NullMarked
public class TenantApplicationService {

    private final TenantRepository tenantRepository;
    private final EventPublisher eventPublisher;

    public TenantApplicationService(
            @NonNull TenantRepository tenantRepository,
            @NonNull EventPublisher eventPublisher) {

        this.tenantRepository = tenantRepository;
        this.eventPublisher = eventPublisher;
    }

    public Tenant provisionTenant(@NonNull String name) {

        final var tenant = Tenant.provision(
                tenantRepository.nextIdentity(), name);
        tenantRepository.save(tenant);
        tenant.domainEvents().forEach(eventPublisher::publish);
        tenant.clearDomainEvents();
        return tenant;
    }

    public Optional<Tenant> tenant(@NonNull TenantId tenantId) {
        return tenantRepository.tenantOfId(tenantId);
    }

    public void deactivateTenant(@NonNull TenantId tenantId) {
        final var tenant = tenantRepository.tenantOfId(tenantId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "The tenant does not exist."));
        tenant.deactivate();
        tenantRepository.save(tenant);
    }

}
