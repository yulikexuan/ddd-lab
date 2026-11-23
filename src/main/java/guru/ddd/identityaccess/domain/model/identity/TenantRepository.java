//: guru.ddd.identityaccess.domain.model.identity.TenantRepository.java

package guru.ddd.identityaccess.domain.model.identity;


import java.util.Optional;

import org.jmolecules.architecture.hexagonal.SecondaryPort;


@SecondaryPort
public interface TenantRepository {

    TenantId nextIdentity();

    void save(Tenant tenant);

    Optional<Tenant> tenantOfId(TenantId tenantId);

}
