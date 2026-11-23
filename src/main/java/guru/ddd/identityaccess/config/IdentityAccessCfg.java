//: guru.ddd.identityaccess.config.IdentityAccessCfg.java

package guru.ddd.identityaccess.config;


import guru.ddd.identityaccess.application.TenantApplicationService;
import guru.ddd.identityaccess.domain.model.identity.TenantRepository;
import guru.ddd.identityaccess.port.adapter.persistence.InMemoryTenantRepository;
import org.jspecify.annotations.NullMarked;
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
            TenantRepository tenantRepository) {

        return new TenantApplicationService(tenantRepository);
    }

}
