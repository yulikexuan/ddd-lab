//: guru.ddd.identityaccess.domain.model.identity.TenantTest.java

package guru.ddd.identityaccess.domain.model.identity;


import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.SoftAssertions.assertSoftly;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.jmolecules.event.types.DomainEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;


@DisplayName("Tenant Test - ")
@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
class TenantTest {

    private static final String HUNDRED_CHARS = "a".repeat(100);

    private static TenantId newTenantId() {
        return TenantId.of(UUID.randomUUID());
    }

    @Nested
    @DisplayName("AggregateRoot contract: equality by getId() only - ")
    class Equality_By_Identity {

        @Test
        void exposes_The_Identity_It_Was_Created_With() {

            // Given
            TenantId id = newTenantId();

            // When
            Tenant tenant = new Tenant(id, "Acme", true);

            // Then
            assertThat(tenant.getId()).isSameAs(id);
        }

        @Test
        void same_Identity_Means_Same_Tenant_Even_When_State_Differs() {

            // Given
            TenantId id = newTenantId();

            // When
            Tenant one = new Tenant(id, "Acme", true);
            Tenant other = new Tenant(id, "Acme Renamed", false);

            // Then
            assertThat(one).isEqualTo(other).hasSameHashCodeAs(other);
        }

        @Test
        void different_Identity_Means_Different_Tenant_Even_When_State_Matches() {

            // When
            Tenant one = new Tenant(newTenantId(), "Acme", true);
            Tenant other = new Tenant(newTenantId(), "Acme", true);

            // Then
            assertThat(one).isNotEqualTo(other)
                    .doesNotHaveSameHashCodeAs(other);
        }

        @Test
        void identity_And_Equality_Survive_State_Changes() {

            // Given
            Tenant tenant = new Tenant(newTenantId(), "Acme", true);
            Tenant snapshot = new Tenant(tenant.getId(),
                    tenant.name(),
                    tenant.isActive());
            int hashBefore = tenant.hashCode();

            // When
            tenant.deactivate();

            // Then
            assertSoftly(softly -> {
                softly.assertThat(tenant).isEqualTo(snapshot);
                softly.assertThat(tenant.hashCode()).isEqualTo(hashBefore);
            });
        }

    }

    @Nested
    @DisplayName("AggregateRoot contract: state changes only through behavior - ")
    class Lifecycle {

        @Test
        void activating_An_Inactive_Tenant_Makes_It_Active() {

            // Given
            Tenant tenant = new Tenant(newTenantId(), "Acme", false);

            // When
            tenant.activate();

            // Then
            assertThat(tenant.isActive()).isTrue();
        }

        @Test
        void deactivating_An_Active_Tenant_Makes_It_Inactive() {

            // Given
            Tenant tenant = new Tenant(newTenantId(), "Acme", true);

            // When
            tenant.deactivate();

            // Then
            assertThat(tenant.isActive()).isFalse();
        }

        @Test
        void activating_Twice_Is_Idempotent() {

            // Given
            Tenant tenant = new Tenant(newTenantId(), "Acme", true);

            // When
            tenant.activate();

            // Then
            assertThat(tenant.isActive()).isTrue();
        }

        @Test
        void deactivating_Twice_Is_Idempotent() {

            // Given
            Tenant tenant = new Tenant(newTenantId(), "Acme", false);

            // When
            tenant.deactivate();

            // Then
            assertThat(tenant.isActive()).isFalse();
        }

    }

    @Nested
    @DisplayName("AggregateRoot contract: guards its invariants - ")
    class Invariants {

        @Test
        void trims_The_Name() {

            // When
            Tenant tenant = new Tenant(newTenantId(), "  Acme  ", true);

            // Then
            assertThat(tenant.name()).isEqualTo("Acme");
        }

        @Test
        void accepts_A_Name_Of_Exactly_100_Characters() {

            // When
            Tenant tenant = new Tenant(newTenantId(),
                    " " + HUNDRED_CHARS + " ",
                    true);

            // Then
            assertThat(tenant.name()).isEqualTo(HUNDRED_CHARS);
        }

        @Test
        void rejects_A_Name_Longer_Than_100_Characters() {

            // When / Then
            assertThatIllegalArgumentException()
                    .isThrownBy(() -> new Tenant(newTenantId(),
                            HUNDRED_CHARS + "a",
                            true))
                    .withMessage("The name must be 100 characters or less.");
        }

        @ParameterizedTest
        @ValueSource(strings = { "", " ", "\t\n" })
        void rejects_A_Blank_Name(String blank) {

            // When / Then
            assertThatIllegalArgumentException()
                    .isThrownBy(() -> new Tenant(newTenantId(), blank, true))
                    .withMessage("The tenant name is required.");
        }

        @Test
        void rejects_A_Missing_Identity() {

            // When / Then
            assertThatNullPointerException().isThrownBy(
                    () -> new Tenant(null, "Acme", true));
        }

        @Test
        void rejects_A_Null_Name() {

            // When / Then
            assertThatNullPointerException().isThrownBy(
                    () -> new Tenant(newTenantId(), null, true));
        }

    }

    @Nested
    @DisplayName("Domain events: provisioning records TenantProvisioned - ")
    class Provisioning {

        @Test
        void provision_Creates_An_Active_Tenant() {

            // Given
            TenantId id = newTenantId();

            // When
            Tenant tenant = Tenant.provision(id, "  Acme  ");

            // Then
            assertSoftly(softly -> {
                softly.assertThat(tenant.getId()).isSameAs(id);
                softly.assertThat(tenant.name()).isEqualTo("Acme");
                softly.assertThat(tenant.isActive()).isTrue();
            });
        }

        @Test
        void provision_Records_Exactly_One_TenantProvisioned() {

            // Given
            TenantId id = newTenantId();
            Instant before = Instant.now();

            // When
            Tenant tenant = Tenant.provision(id, "  Acme  ");

            // Then
            assertThat(tenant.domainEvents())
                    .singleElement()
                    .isInstanceOfSatisfying(
                            TenantProvisioned.class,
                            event -> assertSoftly(softly -> {
                                softly.assertThat(event.tenantId()).isEqualTo(id);
                                softly.assertThat(event.name()).isEqualTo("Acme");
                                softly.assertThat(event.occurredOn())
                                        .isBetween(before, Instant.now());
                            }));
        }

        @Test
        void the_Constructor_Records_No_Event() {

            // When
            Tenant tenant = new Tenant(newTenantId(), "Acme", true);

            // Then
            assertSoftly(softly -> {
                softly.assertThat(tenant.domainEvents()).isEmpty();
                softly.assertThat(tenant.isActive()).isTrue();
            });
        }

        @Test
        void recorded_Events_Are_Read_Only() {

            // Given
            Tenant tenant = Tenant.provision(newTenantId(), "Acme");
            List<DomainEvent> events = tenant.domainEvents();

            // When / Then
            assertSoftly(softly -> {
                softly.assertThatExceptionOfType(UnsupportedOperationException.class)
                        .isThrownBy(events::clear);
                softly.assertThat(tenant.domainEvents()).hasSize(1);
            });
        }

        @Test
        void clearing_Removes_The_Recorded_Events() {

            // Given
            Tenant tenant = Tenant.provision(newTenantId(), "Acme");

            // When
            tenant.clearDomainEvents();

            // Then
            assertThat(tenant.domainEvents()).isEmpty();
        }

        @Test
        void provision_Rejects_A_Blank_Name() {

            // When / Then
            assertThatIllegalArgumentException()
                    .isThrownBy(() -> Tenant.provision(newTenantId(), " "))
                    .withMessage("The tenant name is required.");
        }

        @Test
        void provision_Rejects_A_Missing_Identity() {

            // When / Then
            assertThatNullPointerException().isThrownBy(
                    () -> Tenant.provision(null, "Acme"));
        }

        @Test
        void provision_Rejects_A_Null_Name() {

            // When / Then
            assertThatNullPointerException().isThrownBy(
                    () -> Tenant.provision(newTenantId(), null));
        }

    }

}
