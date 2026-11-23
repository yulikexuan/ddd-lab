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

    public TenantApplicationService(
            @NonNull TenantRepository tenantRepository) {

        this.tenantRepository = tenantRepository;
    }

    public Tenant provisionTenant(@NonNull String name) {
        final Tenant tenant = new Tenant(
                tenantRepository.nextIdentity(), name, true);
        this.tenantRepository.save(tenant);
        return tenant;
    }

    public Optional<Tenant> tenant(@NonNull TenantId tenantId) {
        return this.tenantRepository.tenantOfId(tenantId);
    }

    public void deactivateTenant(@NonNull TenantId tenantId) {
        final var tenant = this.tenantRepository.tenantOfId(tenantId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "The tenant does not exist."));
        tenant.deactivate();
        this.tenantRepository.save(tenant);
    }

}
