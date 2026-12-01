//: guru.ddd.collaboration.application.InMemoryProvisionedTenantsTest.java

package guru.ddd.collaboration.application;


import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.SoftAssertions.assertSoftly;

import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;


@DisplayName("InMemoryProvisionedTenants Test - ")
@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
class InMemoryProvisionedTenantsTest {

    private ProvisionedTenants tenants;

    @BeforeEach
    void setUp() {
        tenants = new InMemoryProvisionedTenants();
    }

    private static String anyTenantId() {
        return UUID.randomUUID().toString();
    }

    @Nested
    @DisplayName("Register and look up - ")
    class Register {

        @Test
        void starts_Empty() {

            // When / Then
            assertThat(tenants.count()).isZero();
        }

        @Test
        void a_Registered_Tenant_Is_Contained_And_Counted() {

            // Given
            String tenantId = anyTenantId();

            // When
            tenants.register(tenantId);

            // Then
            assertSoftly(softly -> {
                softly.assertThat(tenants.contains(tenantId)).isTrue();
                softly.assertThat(tenants.count()).isEqualTo(1);
            });
        }

        @Test
        void an_Unregistered_Tenant_Is_Not_Contained() {

            // Given
            tenants.register(anyTenantId());

            // When / Then
            assertThat(tenants.contains(anyTenantId())).isFalse();
        }

        @Test
        void registering_Twice_Counts_Once() {

            // Given
            String tenantId = anyTenantId();

            // When
            tenants.register(tenantId);
            tenants.register(tenantId);

            // Then
            assertThat(tenants.count()).isEqualTo(1);
        }

        @Test
        void concurrent_Registrations_Are_All_Counted() {

            // Given
            int registrations = 10_000;

            // When
            try (ExecutorService executor =
                         Executors.newVirtualThreadPerTaskExecutor()) {

                IntStream.range(0, registrations).forEach(i ->
                        executor.submit(() -> tenants.register("tenant-" + i)));
            }

            // Then
            assertThat(tenants.count()).isEqualTo(registrations);
        }

    }

    @Nested
    @DisplayName("Null arguments - ")
    class Null_Arguments {

        @Test
        void register_Rejects_A_Null_Id() {

            // When / Then
            assertThatNullPointerException()
                    .isThrownBy(() -> tenants.register(null));
        }

        @Test
        void contains_Rejects_A_Null_Id() {

            // When / Then
            assertThatNullPointerException()
                    .isThrownBy(() -> tenants.contains(null));
        }

    }

}
