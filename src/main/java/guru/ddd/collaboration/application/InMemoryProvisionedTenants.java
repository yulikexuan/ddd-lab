//: guru.ddd.collaboration.application.InMemoryProvisionedTenants.java

package guru.ddd.collaboration.application;


import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import lombok.NonNull;
import org.jspecify.annotations.NullMarked;


@NullMarked
public final class InMemoryProvisionedTenants implements ProvisionedTenants {

    private final Set<String> provisionedTenantIds = ConcurrentHashMap.newKeySet();

    @Override
    public void register(@NonNull String tenantId) {
        provisionedTenantIds.add(tenantId);
    }

    @Override
    public boolean contains(@NonNull String tenantId) {
        return provisionedTenantIds.contains(tenantId);
    }

    @Override
    public int count() {
        return provisionedTenantIds.size();
    }

}
