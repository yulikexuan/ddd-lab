//: guru.ddd.collaboration.port.adapter.messaging.TenantProvisionedListener.java

package guru.ddd.collaboration.port.adapter.messaging;


import guru.ddd.collaboration.application.ProvisionedTenants;
import guru.ddd.identityaccess.domain.model.identity.TenantProvisioned;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NullMarked;
import org.springframework.modulith.events.ApplicationModuleListener;


@NullMarked
@RequiredArgsConstructor
public class TenantProvisionedListener {

    @NonNull
    private final ProvisionedTenants provisionedTenants;

    @ApplicationModuleListener
    public void on(TenantProvisioned event) {
        this.provisionedTenants.register(event.tenantId().id());
    }

}
