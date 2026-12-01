//: guru.ddd.collaboration.port.adapter.messaging.TenantProvisionedListenerTest.java

package guru.ddd.collaboration.port.adapter.messaging;


import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.mockito.BDDMockito.then;

import java.time.Instant;
import java.util.UUID;

import guru.ddd.collaboration.application.ProvisionedTenants;
import guru.ddd.identityaccess.domain.model.identity.TenantId;
import guru.ddd.identityaccess.domain.model.identity.TenantProvisioned;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;


@ExtendWith(MockitoExtension.class)
@DisplayName("TenantProvisionedListener Test - ")
@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
class TenantProvisionedListenerTest {

    @Mock
    private ProvisionedTenants provisionedTenants;

    private TenantProvisionedListener listener;

    @BeforeEach
    void setUp() {
        listener = new TenantProvisionedListener(provisionedTenants);
    }

    @Test
    void registers_The_Id_Of_The_Provisioned_Tenant() {

        // Given
        TenantId tenantId = TenantId.of(UUID.randomUUID());

        // When
        listener.on(new TenantProvisioned(tenantId, "Acme", Instant.now()));

        // Then
        then(provisionedTenants).should().register(tenantId.id());
    }

    @Test
    void rejects_A_Null_Event() {

        // When / Then
        assertThatNullPointerException().isThrownBy(() -> listener.on(null));
    }

    @Test
    void constructor_Rejects_Null_ProvisionedTenants() {

        // When / Then
        assertThatNullPointerException()
                .isThrownBy(() -> new TenantProvisionedListener(null));
    }

}
