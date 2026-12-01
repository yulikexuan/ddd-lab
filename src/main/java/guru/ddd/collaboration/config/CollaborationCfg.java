//: guru.ddd.collaboration.config.CollaborationCfg.java

package guru.ddd.collaboration.config;


import guru.ddd.collaboration.application.InMemoryProvisionedTenants;
import guru.ddd.collaboration.application.ProvisionedTenants;
import guru.ddd.collaboration.port.adapter.messaging.TenantProvisionedListener;
import lombok.NonNull;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;


@Configuration
class CollaborationCfg {

    @Bean
    ProvisionedTenants provisionedTenants() {
        return new InMemoryProvisionedTenants();
    }

    @Bean
    TenantProvisionedListener tenantProvisionedListener(
            ProvisionedTenants provisionedTenants) {

        return new TenantProvisionedListener(provisionedTenants);
    }

}
