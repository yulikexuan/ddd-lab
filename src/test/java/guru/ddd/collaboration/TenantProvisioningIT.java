//: guru.ddd.collaboration.TenantProvisioningIT.java

package guru.ddd.collaboration;


import static io.zonky.test.db.AutoConfigureEmbeddedDatabase.DatabaseProvider.ZONKY;
import static io.zonky.test.db.AutoConfigureEmbeddedDatabase.DatabaseType.POSTGRES;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.SoftAssertions.assertSoftly;
import static org.awaitility.Awaitility.await;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import guru.ddd.collaboration.application.ProvisionedTenants;
import guru.ddd.collaboration.port.adapter.messaging.TenantProvisionedListener;
import guru.ddd.identityaccess.application.TenantApplicationService;
import guru.ddd.identityaccess.domain.model.identity.Tenant;
import guru.ddd.identityaccess.domain.model.identity.TenantProvisioned;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase;
import org.jmolecules.event.annotation.DomainEventHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator.ReplaceUnderscores;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.modulith.test.EnableScenarios;
import org.springframework.modulith.test.Scenario;


/**
 * Scenario is Spring Modulith's test helper for event-driven flows between modules.
 * Each test follows the same three steps:
 *
 *   stimulate (do something)  →  wait (until something happens)  →  verify (assert)
 *
 * You get one Scenario per test method, as a method parameter:
 *   void myTest(Scenario scenario).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@AutoConfigureEmbeddedDatabase(type = POSTGRES, provider = ZONKY)
@EnableScenarios
@Import(TenantProvisioningIT.DomainEventHandlerProbe.class)
@DisplayName("Tenant provisioning reaches collaboration - ")
@DisplayNameGeneration(ReplaceUnderscores.class)
class TenantProvisioningIT {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    @TestConfiguration
    static class DomainEventHandlerProbe {

        private final List<TenantProvisioned> received = new CopyOnWriteArrayList<>();

        @DomainEventHandler
        void on(TenantProvisioned event) {
            this.received.add(event);
        }

        List<TenantProvisioned> received() {
            return List.copyOf(this.received);
        }

    }

    @Autowired
    private TenantApplicationService service;

    @Autowired
    private ProvisionedTenants provisionedTenants;

    @Autowired
    private DomainEventHandlerProbe probe;

    @Autowired
    private JdbcTemplate jdbc;

    @Test // E3
    void provisioning_Without_A_Transaction_Leaves_The_Publication_Unprocessed() {

        // Given /When
        final Tenant tenant = this.service.provisionTenant("Acme");
        final var id = tenant.getId();

        // Then
        await().during(Duration.ofSeconds(3L)).atMost(Duration.ofSeconds(4L))
                .untilAsserted(() -> assertThat(pendingPublicationsOf(tenant))
                        .singleElement()
                        .satisfies(row -> {
                            assertSoftly(softly -> {
                                softly.assertThat(row.get("status"))
                                        .asString()
                                        .isEqualTo("PUBLISHED");
                                softly.assertThat(row.get("completion_attempts"))
                                        .isEqualTo(1);
                                softly.assertThat(this.provisionedTenants
                                        .contains(id.id())).isFalse();
                            });
                        }));

    }

    private List<Map<String, Object>> pendingPublicationsOf(Tenant tenant) {
        return this.jdbc.queryForList("""
                SELECT status, completion_attempts FROM event_publication
                 WHERE event_type = ? AND serialized_event LIKE ?
                """, TenantProvisioned.class.getName(), "%" + tenant.getId().id() + "%");
    }

    @Test
    void provisioning_Registers_The_Tenant_In_Collaboration(Scenario scenario) {

        // Given
        int before = this.provisionedTenants.count();

        // When / Then
        scenario.stimulate(() -> this.service.provisionTenant("Acme"))
                .andWaitForStateChange(
                        this.provisionedTenants::count,
                        count -> count > before)
                .andVerify((_, tenant) -> assertThat(
                        this.provisionedTenants.contains(tenant.getId().id())).isTrue());
    }

    @Test
    void provisioning_Publishes_TenantProvisioned_With_The_Tenant_Id(Scenario scenario) {

        // Given
        int before = this.provisionedTenants.count();

        // When / Then
        scenario.stimulate(() -> this.service.provisionTenant("Acme"))
                .andWaitForStateChange(
                        this.provisionedTenants::count,
                        count -> count > before)
                .andExpect(TenantProvisioned.class)
                .toArriveAndVerify((event, tenant) ->
                        assertThat(event.tenantId()).isEqualTo(tenant.getId()));
    }

    @Test
    void the_Listener_Publication_Is_Archived_As_Completed(Scenario scenario) {

        // Given
        int before = this.provisionedTenants.count();

        // When / Then
        scenario.stimulate(() -> this.service.provisionTenant("Acme"))
                .andWaitForStateChange(
                        this.provisionedTenants::count,
                        count -> count > before)
                .andVerify((_, tenant) ->
                        await().atMost(TIMEOUT).untilAsserted(
                                () -> assertThat(archivedPublicationsOf(tenant))
                                        .singleElement()
                                        .satisfies(row ->
                                                assertSoftly(softly -> {
                                                    softly.assertThat(row.get("listener_id"))
                                                            .asString()
                                                            .contains(TenantProvisionedListener.class.getName());
                                                    softly.assertThat(row.get("status"))
                                                            .isEqualTo("COMPLETED");
                                        }))
                        )
                );
    }

    @Test
    void find_Out_Whether_A_DomainEventHandler_Method_Receives_The_Event(
            Scenario scenario) {

        // Given
        int before = this.provisionedTenants.count();

        // When
        scenario.stimulate(() -> this.service.provisionTenant("Acme"))
                .andWaitForStateChange(
                        this.provisionedTenants::count,
                        count -> count > before)
                .andVerify((_, _) -> {
                    // Then
                    assertThat(probe.received()).isEmpty();
                });
    }

    private List<Map<String, Object>> archivedPublicationsOf(Tenant tenant) {
        return this.jdbc.queryForList("""
                SELECT listener_id, status FROM event_publication_archive
                 WHERE event_type = ? AND serialized_event LIKE ?
                """, TenantProvisioned.class.getName(), "%" + tenant.getId().id() + "%");
    }

}
