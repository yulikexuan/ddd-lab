//: guru.ddd.identityaccess.application.TenantApplicationServiceTest.java

package guru.ddd.identityaccess.application;


import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.SoftAssertions.assertSoftly;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willReturn;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;

import java.util.UUID;

import guru.ddd.identityaccess.domain.model.identity.Tenant;
import guru.ddd.identityaccess.domain.model.identity.TenantId;
import guru.ddd.identityaccess.domain.model.identity.TenantProvisioned;
import guru.ddd.identityaccess.port.adapter.persistence.InMemoryTenantRepository;
import org.jmolecules.event.types.DomainEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;


@ExtendWith(MockitoExtension.class)
@DisplayName("TenantApplicationService Test - ")
@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
class TenantApplicationServiceTest {

    @Spy
    private InMemoryTenantRepository repository;

    @Mock
    private EventPublisher eventPublisher;

    @Captor
    private ArgumentCaptor<DomainEvent> published;

    private TenantApplicationService service;

    @BeforeEach
    void setUp() {
        service = new TenantApplicationService(repository, eventPublisher);
    }

    private static TenantId anyTenantId() {
        return TenantId.of(UUID.randomUUID());
    }

    private Tenant savedTenant(String name) {
        Tenant tenant = new Tenant(anyTenantId(), name, true);
        repository.save(tenant);
        clearInvocations(repository);
        return tenant;
    }

    @Nested
    @DisplayName("Provision a tenant - ")
    class Provision_Tenant {

        @Test
        void provisioning_Saves_An_Active_Tenant_Under_The_Next_Identity() {

            // Given
            TenantId next = anyTenantId();
            willReturn(next).given(repository).nextIdentity();

            // When
            Tenant tenant = service.provisionTenant("Acme");

            // Then
            assertSoftly(softly -> {
                softly.assertThat(tenant.getId()).isEqualTo(next);
                softly.assertThat(tenant.name()).isEqualTo("Acme");
                softly.assertThat(tenant.isActive()).isTrue();
                softly.assertThat(repository.tenantOfId(next)).containsSame(tenant);
            });
            then(repository).should().save(tenant);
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
        void blank_Name_Is_Rejected_And_Nothing_Is_Saved_Or_Published() {

            // When / Then
            assertThatIllegalArgumentException()
                    .isThrownBy(() -> service.provisionTenant("  "))
                    .withMessage("The tenant name is required.");
            then(repository).should(never()).save(any());
            then(eventPublisher).shouldHaveNoInteractions();
        }

    }

    @Nested
    @DisplayName("Publish the recorded events - ")
    class Publish_Events {

        @Test
        void provisioning_Publishes_One_TenantProvisioned_For_The_Tenant() {

            // When
            Tenant tenant = service.provisionTenant("Acme");

            // Then
            then(eventPublisher).should().publish(published.capture());
            assertThat(published.getValue()).isInstanceOfSatisfying(
                    TenantProvisioned.class,
                    event -> assertThat(event.tenantId())
                            .isEqualTo(tenant.getId()));
        }

        @Test
        void the_Tenant_Is_Saved_Before_Its_Events_Are_Published() {

            // When
            Tenant tenant = service.provisionTenant("Acme");

            // Then
            InOrder inOrder = inOrder(repository, eventPublisher);
            then(repository).should(inOrder).save(tenant);
            then(eventPublisher).should(inOrder).publish(any(TenantProvisioned.class));
        }

        @Test
        void published_Events_Are_Cleared_From_The_Tenant() {

            // When
            Tenant tenant = service.provisionTenant("Acme");

            // Then
            assertThat(tenant.domainEvents()).isEmpty();
        }

        @Test
        void deactivating_Publishes_Nothing() {

            // Given
            Tenant acme = savedTenant("Acme");

            // When
            service.deactivateTenant(acme.getId());

            // Then
            then(eventPublisher).shouldHaveNoInteractions();
        }

    }

    @Nested
    @DisplayName("Look up a tenant - ")
    class Look_Up_Tenant {

        @Test
        void finds_A_Saved_Tenant() {

            // Given
            Tenant acme = savedTenant("Acme");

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
            Tenant acme = savedTenant("Acme");

            // When
            service.deactivateTenant(acme.getId());

            // Then
            assertThat(acme.isActive()).isFalse();
            then(repository).should().save(acme);
        }

        @Test
        void unknown_Tenant_Is_Rejected_And_Nothing_Is_Saved() {

            // When / Then
            assertThatIllegalArgumentException()
                    .isThrownBy(() -> service.deactivateTenant(anyTenantId()))
                    .withMessage("The tenant does not exist.");
            then(repository).should(never()).save(any());
        }

    }

    @Nested
    @DisplayName("Null arguments - ")
    class Null_Arguments {

        @Test
        void constructor_Rejects_A_Null_Repository() {

            // When / Then
            assertThatNullPointerException().isThrownBy(
                    () -> new TenantApplicationService(null, eventPublisher));
        }

        @Test
        void constructor_Rejects_A_Null_EventPublisher() {

            // When / Then
            assertThatNullPointerException().isThrownBy(
                    () -> new TenantApplicationService(repository, null));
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
