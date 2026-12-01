//: guru.ddd.identityaccess.config.IdentityAccessCfg.java

package guru.ddd.identityaccess.config;


import guru.ddd.identityaccess.application.EventPublisher;
import guru.ddd.identityaccess.application.TenantApplicationService;
import guru.ddd.identityaccess.domain.model.identity.TenantRepository;
import guru.ddd.identityaccess.port.adapter.messaging.SpringEventPublisher;
import guru.ddd.identityaccess.port.adapter.persistence.InMemoryTenantRepository;
import org.jspecify.annotations.NullMarked;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;


@NullMarked
@Configuration
class IdentityAccessCfg {

    @Bean
    TenantRepository tenantRepository() {
        return new InMemoryTenantRepository();
    }

    @Bean
    TenantApplicationService tenantApplicationService(
            TenantRepository tenantRepository, EventPublisher eventPublisher) {

        return new TenantApplicationService(tenantRepository, eventPublisher);
    }

    @Bean
    EventPublisher eventPublisher(ApplicationEventPublisher appEventPublisher) {
        return new SpringEventPublisher(appEventPublisher);
    }
}
