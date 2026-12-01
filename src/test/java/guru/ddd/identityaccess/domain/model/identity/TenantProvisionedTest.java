//: guru.ddd.identityaccess.domain.model.identity.TenantProvisionedTest.java

package guru.ddd.identityaccess.domain.model.identity;


import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import java.time.Instant;
import java.util.UUID;

import org.jmolecules.event.types.DomainEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Test;


@DisplayName("TenantProvisioned Test - ")
@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
class TenantProvisionedTest {

    private static final TenantId TENANT_ID = TenantId.of(UUID.randomUUID());

    @Test
    void is_A_jMolecules_Domain_Event() {

        // When / Then
        assertThat(TenantProvisioned.class).isAssignableTo(DomainEvent.class);
    }

    @Test
    void rejects_A_Missing_Tenant_Id() {

        // When / Then
        assertThatNullPointerException().isThrownBy(
                () -> new TenantProvisioned(null, "Acme", Instant.now()));
    }

    @Test
    void rejects_A_Missing_Name() {

        // When / Then
        assertThatNullPointerException().isThrownBy(
                () -> new TenantProvisioned(TENANT_ID, null, Instant.now()));
    }

    @Test
    void rejects_A_Missing_Occurrence_Time() {

        // When / Then
        assertThatNullPointerException().isThrownBy(
                () -> new TenantProvisioned(TENANT_ID, "Acme", null));
    }

}
