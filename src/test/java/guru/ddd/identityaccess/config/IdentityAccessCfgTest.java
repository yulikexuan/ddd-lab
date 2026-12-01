//: guru.ddd.identityaccess.config.IdentityAccessCfgTest.java

package guru.ddd.identityaccess.config;


import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import guru.ddd.identityaccess.application.EventPublisher;
import guru.ddd.identityaccess.application.TenantApplicationService;
import guru.ddd.identityaccess.domain.model.identity.Tenant;
import guru.ddd.identityaccess.domain.model.identity.TenantProvisioned;
import guru.ddd.identityaccess.domain.model.identity.TenantRepository;
import guru.ddd.identityaccess.port.adapter.messaging.SpringEventPublisher;
import guru.ddd.identityaccess.port.adapter.persistence.InMemoryTenantRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;


@SpringJUnitConfig(IdentityAccessCfg.class)
@RecordApplicationEvents
@DisplayName("IdentityAccessCfg Test - ")
@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
class IdentityAccessCfgTest {

    @Autowired
    private ApplicationContext context;

    @Autowired
    private ApplicationEvents events;

    @Test
    void the_In_Memory_Adapter_Is_The_Only_TenantRepository() {

        // When
        final Map<String, TenantRepository> repositories =
                context.getBeansOfType(TenantRepository.class);

        // Then
        assertThat(repositories.values()).singleElement()
                .isInstanceOf(InMemoryTenantRepository.class);
    }

    @Test
    void the_Spring_Adapter_Is_The_Only_EventPublisher() {

        // When
        final Map<String, EventPublisher> publishers =
                context.getBeansOfType(EventPublisher.class);

        // Then
        assertThat(publishers.values()).singleElement()
                .isInstanceOf(SpringEventPublisher.class);
    }

    @Test
    void the_Application_Service_Saves_Through_That_Repository() {

        // Given
        final TenantApplicationService service =
                context.getBean(TenantApplicationService.class);
        TenantRepository repository = context.getBean(TenantRepository.class);

        // When
        Tenant acme = service.provisionTenant("Acme");

        // Then
        assertThat(repository.tenantOfId(acme.getId())).containsSame(acme);
    }

    @Test
    void provisioning_Publishes_TenantProvisioned_Into_The_Spring_Context() {

        // Given
        final TenantApplicationService service =
                context.getBean(TenantApplicationService.class);

        // When
        Tenant acme = service.provisionTenant("Acme");

        // Then
        assertThat(events.stream(TenantProvisioned.class)).singleElement()
                .extracting(TenantProvisioned::tenantId)
                .isEqualTo(acme.getId());
    }

}
