//: guru.ddd.collaboration.config.CollaborationCfgTest.java

package guru.ddd.collaboration.config;


import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.UUID;

import guru.ddd.collaboration.application.ProvisionedTenants;
import guru.ddd.collaboration.port.adapter.messaging.TenantProvisionedListener;
import guru.ddd.identityaccess.domain.model.identity.TenantId;
import guru.ddd.identityaccess.domain.model.identity.TenantProvisioned;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;


@SpringJUnitConfig(CollaborationCfg.class)
@DisplayName("CollaborationCfg Test - ")
@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
class CollaborationCfgTest {

    @Autowired
    private ApplicationContext context;

    @Test
    void there_Is_Exactly_One_ProvisionedTenants() {

        // When / Then
        assertThat(context.getBeansOfType(ProvisionedTenants.class)).hasSize(1);
    }

    @Test
    void the_Listener_Registers_Into_That_ProvisionedTenants() {

        // Given
        TenantProvisionedListener listener =
                context.getBean(TenantProvisionedListener.class);
        ProvisionedTenants provisionedTenants =
                context.getBean(ProvisionedTenants.class);
        TenantId tenantId = TenantId.of(UUID.randomUUID());

        // When
        listener.on(new TenantProvisioned(tenantId, "Acme", Instant.now()));

        // Then
        assertThat(provisionedTenants.contains(tenantId.id())).isTrue();
    }

}
