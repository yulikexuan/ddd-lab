# Plan — scaffold jMolecules Week J4 (domain events — `identityaccess` → `collaboration`)

Decisions: 
- Aggregate records events + `EventPublisher` secondary port (core stays Spring-free) 
- `TenantProvisioned(TenantId, String name, Instant occurredOn)` in `domain.model.identity`, `implements DomainEvent` 
- type-level `@Port` + `@NamedInterface` on `TenantProvisioned` and `TenantId` 
- `@ApplicationModuleListener` in collaboration, `*IT` with `@EnableScenarios` + Zonky 
- minimal collaboration side 
- branch `week-j04` 
- stubs, you fill them.

## Verified facts (sources: jmolecules-archunit 0.33.0, jmolecules-events / -spring 0.33.0 / 2.0.1, spring-modulith-test 2.1.2)

- SEMI_STRICT: 
  - a `@PrimaryAdapter` may access only ports (primary, unqualified), unqualified adapters and unannotated types 
    - so `@Application` types are off limits (`VerificationDepth.augmentPrimary`). 
  - A listener taking an `@Application` event → red. 
  - Unqualified `@Port` is allowed from core, ports and both adapter kinds.
- `jmolecules-spring` 0.33.0 has converters, Jackson and web autoconfig only; 
  - no runtime wiring for `@DomainEventHandler` (its methods aren't registered as listeners). 
  - Only the `jmolecules-bytebuddy` build plugin (not in the pom) adds `@EventListener` to them, never `@ApplicationModuleListener` (0.33.0 and 1.6.0).
- `@EnableScenarios` (`ScenarioParameterResolver`) works without `@ApplicationModuleTest`.
- `Scenario.stimulate(Supplier<S>)` → `andWaitForStateChange(..)` → `andVerify(BiConsumer<state, S>)`.

## Layout

```
main  identityaccess.domain.model.identity     Tenant (+events), TenantProvisioned (new)
      identityaccess.application               TenantApplicationService (+EventPublisher), EventPublisher (new port)
      identityaccess.port.adapter.messaging    SpringEventPublisher (new)
      collaboration.application                ProvisionedTenants (new)
      collaboration.port.adapter.messaging     TenantProvisionedListener (new)
      collaboration.config                     CollaborationCfg (beans: yours)
test  identityaccess..                         TenantTest+, TenantApplicationServiceTest*, SpringEventPublisherTest,
                                               IdentityAccessCfgTest+, HexagonalArchitectureTest*
      collaboration..                          ProvisionedTenantsTest, TenantProvisionedListenerTest, CollaborationCfgTest,
                                               HexagonalArchitectureTest, TenantProvisioningIT (Scenario)
docs  docs/iddd/jmolecules/labs/J4-spec.md
```

## Stubs (bodies throw `UnsupportedOperationException("TODO J4")`; no new stereotypes / package-info / `@NamedInterface`)

| Type                                     | API                                                                                         |
|------------------------------------------|---------------------------------------------------------------------------------------------|
| `TenantProvisioned` (record, complete)   | `(TenantId tenantId, String name, Instant occurredOn)`, `implements DomainEvent`, null → NPE |
| `Tenant` (+)                             | `static Tenant provision(TenantId, String)`, `List<DomainEvent> domainEvents()`, `void clearDomainEvents()` |
| `EventPublisher` (interface, complete)   | `void publish(DomainEvent)`                                                                 |
| `SpringEventPublisher` (final)           | `(ApplicationEventPublisher)`, implements `EventPublisher`                                   |
| `TenantApplicationService` (changed)     | `(TenantRepository, EventPublisher)`; `provisionTenant`: `TODO J4`                            |
| `ProvisionedTenants` (final)             | `void register(String tenantId)`, `boolean contains(String)`, `int count()`                  |
| `TenantProvisionedListener`              | `(ProvisionedTenants)`, `void on(TenantProvisioned)`                                         |

Rules: `provision` → active tenant + one `TenantProvisioned`; the constructor raises nothing (J5 rehydrates through it) ·
`domainEvents()` unmodifiable · service: save → publish each → clear; bad name → nothing saved or published ·
`ProvisionedTenants` thread-safe and idempotent (registering twice counts once) · listener registers `tenantId().id()` ·
`null` → NPE.

## Failing tests

- Unit: rules above (the service test uses the spy repo + a Mockito `EventPublisher`, `InOrder` for save → publish).
- Cfg: `IdentityAccessCfgTest` + an `EventPublisher` bean; `CollaborationCfgTest` (`@SpringJUnitConfig`) both beans wired.
- `identityaccess.HexagonalArchitectureTest`: + `port.adapter.messaging` `@SecondaryAdapter`, `EventPublisher`
  `@SecondaryPort`, `TenantProvisioned` / `TenantId` `@Port`; STRICT flagged set re-probed.
- `collaboration.HexagonalArchitectureTest`: `application` `@Application`, `port.adapter.messaging` `@PrimaryAdapter`,
  `ProvisionedTenants` `@PrimaryPort`; SEMI_STRICT over both modules; core Spring-free.
- `ModuleStructureTest`: red from the start (collaboration → non-exposed type) until §3 is done.
- `TenantProvisioningIT`: provisioning → listener registers the id (state change); `TenantProvisioned` published with the
  tenant's id; archive row `COMPLETED` for the listener; find-out probe `@DomainEventHandler` bean + `fail("TODO J4")`
  (you write the assertion).

## Spec (`J4-spec.md`, J3 format)

Goal, status, API, rules, stereotypes + named interfaces, SEMI_STRICT/`@Port` explanation, experiments, run, done when, note prompts.
Experiments (each probed on a reference solution first; drop any that don't behave):
E1 drop `@Port` from the event (SEMI_STRICT red) · E2 drop `@NamedInterface` from `TenantId` (Modulith red) ·
E3 provision outside a transaction (listener never fires, doc §4.2; check for a registry row) · E4 listener throws
(tenant saved, publication `FAILED`) · E5 `Documenter` canvases list the event and listener; swap to `@DomainEventHandler`:
the canvas still lists it, the IT fails (documents vs wires).
Note prompts: `@DomainEvent` vs type · find-out answer + what ByteBuddy adds · is an event part of a port? · where the tx
boundary goes with a Spring-free app layer (E3) · recorded events vs Spring Data `@DomainEvents` (J5) vs Vernon's static
publisher · `@Externalized` (read only) · idempotent receiver on republish.

## Verify

- Build the reference solution, probe E1–E5 and the STRICT set, then strip back to stubs.
- `mvn test-compile` green; `mvn test`: only J4 tests red, each for the right reason; J1–J3 green except the changed
  `TenantApplicationServiceTest` and `HexagonalArchitectureTest` parts, plus `ModuleStructureTest` (expected).
- `CLAUDE.md`: `@EnableScenarios` note; README J4 line → spec link.
- No commit (you commit `JMOL-0004 Domain events` after the lab).

## Outcome (2026-11-24)

Scaffolded; spec `docs/iddd/jmolecules/labs/J4-spec.md`. Deviations from the plan above:
- `@NamedInterface` (`org.springframework.modulith`) broke `core_Is_Spring_Free` → rule now allows annotations from exactly that package (user decision).
- E2 reframed: dropping `@NamedInterface` from `TenantId` stays green (`propagate=true`); red only with `propagate = false` on the event.
- E3: a registry row is written anyway, stuck at `PUBLISHED`.
- E5 reframed: with `@DomainEventHandler` the canvas loses "Events listened to"; `components.puml` still says "listens to"; IT times out.
- Listener left unannotated in the stub (`@ApplicationModuleListener` is the user's); `TenantProvisionedTest` added (green).
- `EventPublicationRegistryIT` / `SchemaInitializationDefaultIT` red until the `EventPublisher` bean exists.
