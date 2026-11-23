//: guru.ddd.identityaccess.port.adapter.persistence.InMemoryTenantRepositoryTest.java

package guru.ddd.identityaccess.port.adapter.persistence;


import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import java.util.UUID;

import guru.ddd.identityaccess.domain.model.identity.Tenant;
import guru.ddd.identityaccess.domain.model.identity.TenantId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;


@DisplayName("InMemoryTenantRepository Test - ")
@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
class InMemoryTenantRepositoryTest {

    private InMemoryTenantRepository repository;

    @BeforeEach
    void setUp() {
        repository = new InMemoryTenantRepository();
    }

    private static TenantId anyTenantId() {
        return TenantId.of(UUID.randomUUID());
    }

    @Nested
    @DisplayName("Identity - ")
    class Identity {

        @Test
        void next_Identity_Is_New_On_Every_Call() {

            // When
            TenantId first = repository.nextIdentity();
            TenantId second = repository.nextIdentity();

            // Then
            assertThat(first).isNotNull().isNotEqualTo(second);
        }

    }

    @Nested
    @DisplayName("Save and find by id - ")
    class Save_And_Find {

        @Test
        void saved_Tenants_Are_Found_By_Their_Ids() {

            // Given
            Tenant acme = new Tenant(anyTenantId(), "Acme", true);
            Tenant globex = new Tenant(anyTenantId(), "Globex", true);

            // When
            repository.save(acme);
            repository.save(globex);

            // Then
            assertThat(repository.tenantOfId(acme.getId())).containsSame(acme);
            assertThat(repository.tenantOfId(globex.getId())).containsSame(globex);
        }

        @Test
        void unknown_Id_Finds_Nothing() {

            // When / Then
            assertThat(repository.tenantOfId(anyTenantId())).isEmpty();
        }

        @Test
        void save_Replaces_The_Tenant_With_The_Same_Id() {

            // Given
            TenantId id = anyTenantId();
            Tenant original = new Tenant(id, "Acme", true);
            Tenant replacement = new Tenant(id, "Acme Corp", false);
            repository.save(original);

            // When
            repository.save(replacement);

            // Then
            assertThat(repository.tenantOfId(id)).containsSame(replacement);
        }

    }

    @Nested
    @DisplayName("Null arguments - ")
    class Null_Arguments {

        @Test
        void save_Rejects_Null() {

            // When / Then
            assertThatNullPointerException().isThrownBy(() -> repository.save(null));
        }

        @Test
        void tenant_Of_Id_Rejects_Null() {

            // When / Then
            assertThatNullPointerException().isThrownBy(() -> repository.tenantOfId(null));
        }

    }

}
