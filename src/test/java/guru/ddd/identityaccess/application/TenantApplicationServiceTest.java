//: guru.ddd.identityaccess.application.TenantApplicationServiceTest.java

package guru.ddd.identityaccess.application;


import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

import java.util.UUID;

import guru.ddd.identityaccess.domain.model.identity.Tenant;
import guru.ddd.identityaccess.domain.model.identity.TenantId;
import guru.ddd.identityaccess.port.adapter.persistence.InMemoryTenantRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;


@DisplayName("TenantApplicationService Test - ")
@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
class TenantApplicationServiceTest {

    private InMemoryTenantRepository repository;
    private TenantApplicationService service;

    @BeforeEach
    void setUp() {
        repository = spy(new InMemoryTenantRepository());
        service = new TenantApplicationService(repository);
    }

    private static TenantId anyTenantId() {
        return TenantId.of(UUID.randomUUID());
    }

    @Nested
    @DisplayName("Provision a tenant - ")
    class Provision_Tenant {

        @Test
        void provisioning_Saves_An_Active_Tenant_Under_The_Next_Identity() {

            // Given
            TenantId next = anyTenantId();
            doReturn(next).when(repository).nextIdentity();

            // When
            Tenant tenant = service.provisionTenant("Acme");

            // Then
            assertThat(tenant.getId()).isEqualTo(next);
            assertThat(tenant.name()).isEqualTo("Acme");
            assertThat(tenant.isActive()).isTrue();
            verify(repository).save(tenant);
            assertThat(repository.tenantOfId(next)).containsSame(tenant);
        }

        @Test
        void each_Provisioning_Gets_Its_Own_Identity() {

            // When
            Tenant acme = service.provisionTenant("Acme");
            Tenant globex = service.provisionTenant("Globex");

            // Then
            assertThat(acme.getId()).isNotEqualTo(globex.getId());
        }

        @Test
        void blank_Name_Is_Rejected_And_Nothing_Is_Saved() {

            // When / Then
            assertThatIllegalArgumentException()
                    .isThrownBy(() -> service.provisionTenant("  "))
                    .withMessage("The tenant name is required.");
            verify(repository, never()).save(any());
        }

    }

    @Nested
    @DisplayName("Look up a tenant - ")
    class Look_Up_Tenant {

        @Test
        void finds_A_Provisioned_Tenant() {

            // Given
            Tenant acme = service.provisionTenant("Acme");

            // When / Then
            assertThat(service.tenant(acme.getId())).containsSame(acme);
        }

        @Test
        void unknown_Id_Finds_Nothing() {

            // When / Then
            assertThat(service.tenant(anyTenantId())).isEmpty();
        }

    }

    @Nested
    @DisplayName("Deactivate a tenant - ")
    class Deactivate_Tenant {

        @Test
        void deactivating_Deactivates_And_Saves_The_Tenant() {

            // Given
            Tenant acme = service.provisionTenant("Acme");
            clearInvocations(repository);

            // When
            service.deactivateTenant(acme.getId());

            // Then
            assertThat(acme.isActive()).isFalse();
            verify(repository).save(acme);
        }

        @Test
        void unknown_Tenant_Is_Rejected_And_Nothing_Is_Saved() {

            // When / Then
            assertThatIllegalArgumentException()
                    .isThrownBy(() -> service.deactivateTenant(anyTenantId()))
                    .withMessage("The tenant does not exist.");
            verify(repository, never()).save(any());
        }

    }

    @Nested
    @DisplayName("Null arguments - ")
    class Null_Arguments {

        @Test
        void constructor_Rejects_A_Null_Repository() {

            // When / Then
            assertThatNullPointerException()
                    .isThrownBy(() -> new TenantApplicationService(null));
        }

        @Test
        void provision_Tenant_Rejects_A_Null_Name() {

            // When / Then
            assertThatNullPointerException()
                    .isThrownBy(() -> service.provisionTenant(null));
        }

        @Test
        void tenant_Rejects_A_Null_Id() {

            // When / Then
            assertThatNullPointerException().isThrownBy(() -> service.tenant(null));
        }

        @Test
        void deactivate_Tenant_Rejects_A_Null_Id() {

            // When / Then
            assertThatNullPointerException()
                    .isThrownBy(() -> service.deactivateTenant(null));
        }

    }

}
