# Week J4 · Domain events — Spec

* `Tenant.provision(..)` records a `TenantProvisioned`; the application service saves the tenant, then publishes its events through a new secondary port.
* `collaboration` reacts with an `@ApplicationModuleListener`; a `Scenario` integration test proves it end to end.
* Expose the event to other modules (`@NamedInterface`), keep SEMI_STRICT green across both modules (`@Port`), and find out what `@DomainEventHandler` does on this classpath.

| Part                                                                                              | Status                                                               |
|---------------------------------------------------------------------------------------------------|----------------------------------------------------------------------|
| `TenantProvisioned` (record)                                                                      | complete; no stereotype, not exposed                                 |
| `EventPublisher` (interface)                                                                      | complete, unannotated                                                |
| `Tenant.provision`, `domainEvents`, `clearDomainEvents`                                           | stubs: TODO J4                                                       |
| `TenantApplicationService`                                                                        | constructor done; `provisionTenant`: TODO J4                         |
| `ProvisionedTenants` (interface)                                                                  | complete, `@PrimaryPort`                                             |
| `SpringEventPublisher`, `InMemoryProvisionedTenants`, `TenantProvisionedListener`                 | stubs: TODO J4                                                       |
| `IdentityAccessCfg`                                                                               | the service bean wants an `EventPublisher`: your bean                |
| `CollaborationCfg`                                                                                | empty: your beans                                                    |
| `TenantProvisionedTest`                                                                           | green                                                                |
| `TenantTest`, `TenantApplicationServiceTest`, `SpringEventPublisherTest`, `IdentityAccessCfgTest` | red where J4 is involved                                             |
| `InMemoryProvisionedTenantsTest`, `TenantProvisionedListenerTest`, `CollaborationCfgTest`         | red                                                                  |
| both `HexagonalArchitectureTest`s                                                                 | red on the new stereotypes; the rest green from the start (§3)       |
| `TenantProvisioningIT`                                                                            | red; the find-out assertion is yours (§5)                            |
| `ModuleStructureTest`                                                                             | red until §3: collaboration uses the non-exposed `TenantProvisioned` |
| `EventPublicationRegistryIT`, `SchemaInitializationDefaultIT`                                     | red until step 4: no `EventPublisher` bean, the context fails        |

Base packages: 
- `guru.ddd.identityaccess` 
- `guru.ddd.collaboration`

Suggested order: 
1. `identityaccess` (steps 1–4)
2. `collaboration` (5–6)
3. §3
4. the IT
5. §6

| #                  | Do                                                                                          | Current state                    | Turns green                                                                            |
|--------------------|---------------------------------------------------------------------------------------------|----------------------------------|----------------------------------------------------------------------------------------|
| 1 `identityaccess` | `Tenant`: `provision`, `domainEvents`, `clearDomainEvents` (§2)                             | 3× `TODO J4`                     | `TenantTest`                                                                           |
| 2 `identityaccess` | `TenantApplicationService.provisionTenant` (§2)                                             | `TODO J4`                        | `TenantApplicationServiceTest`                                                         |
| 3 `identityaccess` | `SpringEventPublisher`                                                                      | 2× `TODO J4`                     | `SpringEventPublisherTest`                                                             |
| 4 `identityaccess` | `IdentityAccessCfg`: an `EventPublisher` `@Bean`                                            | service bean already asks for it | `IdentityAccessCfgTest`, `EventPublicationRegistryIT`, `SchemaInitializationDefaultIT` |
| 5 `collaboration`  | `InMemoryProvisionedTenants`; `TenantProvisionedListener` with `@ApplicationModuleListener` | 5× `TODO J4`, no annotation      | `InMemoryProvisionedTenantsTest`, `TenantProvisionedListenerTest`                      |
| 6 `collaboration`  | `CollaborationCfg`: 2 `@Bean`s                                                              | empty                            | `CollaborationCfgTest`                                                                 |
| 7                  | §3: 3 `package-info.java`, 4 type annotations, 2 `@NamedInterface`                          | none yet                         | both `HexagonalArchitectureTest`s, `ModuleStructureTest`                               |
| 8                  | §5: run the IT, write the find-out assertion                                                | `fail("TODO J4")`                | `TenantProvisioningIT`                                                                 |
| 9                  | §6: run E1–E5, then revert each (E3 stays, §5)                                              | needs steps 1–8                  | —                                                                                      |
| 10                 | Write the note `J4-domain-events.md`                                                        | not yet written                  | —                                                                                      |

---

## 1. API

| Type                                       | Package                                 | API                                                                                                         |
|--------------------------------------------|-----------------------------------------|-------------------------------------------------------------------------------------------------------------|
| `TenantProvisioned` (record)               | `identityaccess.domain.model.identity`  | `(TenantId tenantId, String name, Instant occurredOn)`, `implements DomainEvent` (jMolecules type)          |
| `Tenant` (+)                               | `identityaccess.domain.model.identity`  | `static Tenant provision(TenantId, String)`, `List<DomainEvent> domainEvents()`, `void clearDomainEvents()` |
| `EventPublisher` (interface)               | `identityaccess.application`            | `void publish(DomainEvent)`                                                                                 |
| `TenantApplicationService` (changed)       | `identityaccess.application`            | `(TenantRepository, EventPublisher)`; `provisionTenant` publishes                                           |
| `SpringEventPublisher` (final class)       | `identityaccess.port.adapter.messaging` | `(ApplicationEventPublisher)`, implements `EventPublisher`                                                  |
| `ProvisionedTenants` (interface)           | `collaboration.application`             | `void register(String tenantId)`, `boolean contains(String tenantId)`, `int count()`                        |
| `InMemoryProvisionedTenants` (final class) | `collaboration.application`             | implements `ProvisionedTenants`                                                                             |
| `TenantProvisionedListener` (class)        | `collaboration.port.adapter.messaging`  | `(ProvisionedTenants)`, `void on(TenantProvisioned)`                                                        |
| `IdentityAccessCfg` / `CollaborationCfg`   | `config`                                | `@Bean`s: + `EventPublisher` (the Spring adapter) / `ProvisionedTenants` and the listener wired to it       |

- Core stays Spring-free: 
  - `EventPublisher` is your port; 
  - only the adapter touches `ApplicationEventPublisher`. 
  - Wire with `@Bean`s, as in J3.
- `ProvisionedTenants` is collaboration's primary port; `InMemoryProvisionedTenants` is a minimal stand-in for its model: 
  - a thread-safe set of tenant ids.
- Leave `TenantProvisionedListener` non-final: 
  - `@Async` and `@Transactional` work through a Spring proxy (a CGLIB subclass).

---

## 2. Rules

**Tenant**
- `provision(id, name)`: a new **active** tenant that has recorded exactly one `TenantProvisioned(id, trimmed name, now)`.
- The constructor records nothing: J5 rehydrates saved tenants through it.
- `domainEvents()`: a read-only view (`UnsupportedOperationException` on change); `clearDomainEvents()` empties it.
- Name rules are the constructor's (`The tenant name is required.` …); `null` → `NullPointerException`.

**TenantApplicationService.provisionTenant(name)**
- `Tenant.provision(nextIdentity(), name)` → `save` → `publish` each recorded event → clear → return the tenant.
- Bad name → nothing saved, nothing published. `deactivateTenant` publishes nothing.

**SpringEventPublisher**: `publish(event)` hands the event to `ApplicationEventPublisher.publishEvent`. `null` → NPE.

**InMemoryProvisionedTenants**: thread-safe; idempotent (registering an id twice counts once); `null` → NPE.

**TenantProvisionedListener**: `on(event)` registers `event.tenantId().id()`; `null` → NPE.

Test doubles:
- `TenantApplicationServiceTest`: Mockito spy on the real repository plus a mock `EventPublisher`; `InOrder` checks save → publish.
- `IdentityAccessCfgTest`: `@RecordApplicationEvents` captures what reaches the Spring context.
- `TenantProvisionedListenerTest` mocks the `ProvisionedTenants` port.

---

## 3. Stereotypes and named interfaces

| Where                                   | Annotation                              | How            |
|-----------------------------------------|-----------------------------------------|----------------|
| `identityaccess.port.adapter.messaging` | `@SecondaryAdapter`                     | `package-info` |
| `EventPublisher`                        | `@SecondaryPort`                        | on the type    |
| `TenantProvisioned`                     | `@Port` + `@NamedInterface("identity")` | on the type    |
| `TenantId`                              | `@Port` + `@NamedInterface("identity")` | on the type    |
| `collaboration.application`             | `@Application`                          | `package-info` |
| `ProvisionedTenants`                    | `@PrimaryPort`                          | on the type    |
| `collaboration.port.adapter.messaging`  | `@PrimaryAdapter`                       | `package-info` |

`@Port` here is the unqualified `org.jmolecules.architecture.hexagonal.Port`; `@NamedInterface` is `org.springframework.modulith.NamedInterface`, named explicitly (§4.2).
`InMemoryProvisionedTenants` gets no stereotype: jmolecules-archunit reads one from the type itself or its package, never from implemented interfaces. So the implementation is core (`@Application`), and SEMI_STRICT keeps the listener on the port.

**Must pass:**
- `ensureHexagonal(SEMI_STRICT)` on each module and on both together (`collaboration.HexagonalArchitectureTest`); `ModuleStructureTest` runs it too.
- `ensureHexagonal(STRICT)` on identityaccess still flags exactly `TenantRepository` and `InMemoryTenantRepository`; the new ports add nothing (probed).
- `core_Is_Spring_Free` in both modules, now with one exception (§4.3).
- `ModuleStructureTest`: collaboration may use only exposed identityaccess types.

**Green from the start:** `no_Other_Type_Carries_A_Hexagonal_Stereotype` (both), `model_Satisfies_Semi_Strict`, `strict_Flags_Only_…`, `both_Modules_Satisfy_Semi_Strict_Together`, `core_Is_Spring_Free` (both), and the J3 stereotype checks. Nothing new is annotated yet, so nothing is rejected.

---

## 4. Why these annotations

Verified against jmolecules-archunit 0.33.0, jmolecules-events / jmolecules-hexagonal-architecture 2.0.1, spring-modulith-core / -test 2.1.2.

### 4.1 `@Port`: SEMI_STRICT and a cross-module listener
- A `@PrimaryAdapter` may use primary ports, unqualified `@Port`s, unqualified adapters and unannotated types, but not core (`@Application`).
- `TenantProvisioned` and `TenantId` sit in `domain.model.identity`, which is `@Application`. A listener taking the event is red (E1).
- A type-level stereotype beats its package's (J3 §4), so `@Port` takes both types out of core.
- An unqualified `@Port` may be used from core, ports and both adapter kinds; `Tenant` keeps using them freely.

### 4.2 `@NamedInterface`: Modulith exposure
- By default a module exposes only its base package. Today's red: `Module 'collaboration' depends on non-exposed type …TenantProvisioned within module 'identityaccess'!`
- On a type, `@NamedInterface` without a name takes the package's local name: the interface is called `identity`.
- We still write `"identity"`: IntelliJ's Spring Modulith inspection flags types exposed by an unnamed type-level `@NamedInterface` as non-exposed, while `ModuleStructureTest` passes. Named, both agree (probed 2026-12-01).
- `propagate = true` (the default) also exposes the module's types that appear in the annotated type's public signatures: `tenantId()` pulls in `TenantId` (E2).

### 4.3 Spring-free core, adjusted
`@NamedInterface` lives in `org.springframework.modulith`, so J3's rule went red on the reference solution.
`core_Is_Spring_Free` now allows **annotations from exactly that package**; `org.springframework.modulith.events`, `.context` and the rest of Spring stay forbidden.
Reasoning: like jMolecules, it is metadata; the JVM ignores annotation classes missing at runtime. Decided 2026-11-24 (note prompt 6).

### 4.4 `@ApplicationModuleListener` and `Scenario`
- `@ApplicationModuleListener` (`org.springframework.modulith.events`) = `@Async` + `@Transactional(REQUIRES_NEW)` + `@TransactionalEventListener` (after commit). Details: [event listener patterns](../../../event_listener_patterns.md) §4–§5.
- The registry stores one publication per listener; `application.yml` sets `completion-mode: archive`, so a completed one moves to `event_publication_archive` as `COMPLETED`.
- `@ApplicationModuleTest` can't bootstrap here, so the IT is `@SpringBootTest` + Zonky + `@EnableScenarios`. `@EnableScenarios` registers the `Scenario` parameter resolver; it needs a `TransactionTemplate` bean (Boot provides one).
- `scenario.stimulate(..)` runs your call in a transaction, so after-commit listeners fire; `andWaitForStateChange(..)` polls (Awaitility, 10 s) until the state counts as changed.

---

## 5. `TenantProvisioningIT`

| Test                                                                    | Proves                                                                                                                      |
|-------------------------------------------------------------------------|-----------------------------------------------------------------------------------------------------------------------------|
| `provisioning_Registers_The_Tenant_In_Collaboration`                    | the listener ran: `ProvisionedTenants` contains the new tenant's id                                                         |
| `provisioning_Publishes_TenantProvisioned_With_The_Tenant_Id`           | the event reached the context, carrying the tenant's id                                                                     |
| `the_Listener_Publication_Is_Archived_As_Completed`                     | one archived publication for `TenantProvisionedListener`, status `COMPLETED`                                                |
| `find_Out_Whether_A_DomainEventHandler_Method_Receives_The_Event`       | **yours**: replace `fail("TODO J4")` with an assertion on `probe.received()`                                                |
| `provisioning_Without_A_Transaction_Leaves_The_Publication_Unprocessed` | yours, kept from E3: no transaction, so the listener never runs; for 3 s the row stays `PUBLISHED`, `completion_attempts` 1 |

The probe (`DomainEventHandlerProbe`, a `@TestConfiguration` bean) records every `TenantProvisioned` that reaches its `@DomainEventHandler` method.
Every `Scenario` test waits for the collaboration listener first, so no listener from an earlier test is still running.
The E3 test uses `await().during(3 s).atMost(4 s)`: it passes only if the row stays unchanged for 3 s in a row.

---

## 6. Experiments (break, run, observe, revert)

Probed on a reference solution on 2026-11-24. Start each one from unbroken code; E2 (b) builds on E2 (a). E3 is kept as a test (§5); E4 and E5 re-probed with it on 2026-12-01.
Run with `mvn clean …`.

| #  | Change                                                                                                                                                                                                                                                                                                         | Expected                                                                                                                                                                                                                                                                                                                                                                                                                                               | Caught by                     |
|----|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|-------------------------------|
| E1 | Remove `@Port` from `TenantProvisioned`                                                                                                                                                                                                                                                                        | `ModuleStructureTest` and `both_Modules_Satisfy_Semi_Strict_Together` red, 2 messages: `TenantProvisionedListener.on(..)` *has parameter of type* `TenantProvisioned` and *calls method* `TenantProvisioned.tenantId()`. LENIENT passes; STRICT adds the listener to its flagged set                                                                                                                                                                   | jMolecules (SEMI_STRICT)      |
| E2 | (a) Remove `@NamedInterface` from `TenantId`. (b) Then change `TenantProvisioned`'s to `@NamedInterface(value = "identity", propagate = false)`                                                                                                                                                                | (a) still green: `identity` = `TenantProvisioned` + `TenantId`, propagated from `tenantId()`. (b) `ModuleStructureTest` red: `Module 'collaboration' depends on non-exposed type …TenantId within module 'identityaccess'!`                                                                                                                                                                                                                            | Modulith (named interfaces)   |
| E3 | Kept as `provisioning_Without_A_Transaction_Leaves_The_Publication_Unprocessed` (§5): call `service.provisionTenant(..)` directly (no `Scenario`, no transaction); watch for 3 s; query `event_publication` by the tenant id (`serialized_event LIKE '%<id>%'`)                                                | the listener never runs (`contains` false); the tenant is saved; `event_publication` holds one row, status `PUBLISHED`, `completion_attempts` 1, never archived                                                                                                                                                                                                                                                                                        | only your assertion; no error |
| E4 | Listener body: `throw new IllegalStateException("collaboration is down")` instead of registering                                                                                                                                                                                                               | the tenant is saved; the publication stays in `event_publication` as `FAILED` (`completion_attempts` 1); the 4 `Scenario` tests time out after 10 s (`ConditionTimeoutException`); the E3 test stays green (no transaction, so the listener never runs)                                                                                                                                                                                                | registry status; the IT       |
| E5 | Throwaway test: `new Documenter(ApplicationModules.of("guru.ddd", resideInAPackage("guru.ddd.config.."))).writeModuleCanvases().writeModulesAsPlantUml()`; output in `target/spring-modulith-docs/`. Then swap `@ApplicationModuleListener` for jMolecules `@DomainEventHandler`, run it again, and run the IT | before: collaboration canvas *Events listened to: TenantProvisioned (async)*; identityaccess canvas *Published events: TenantProvisioned created by `Tenant.provision(…)`*; `components.puml`: Collaboration → Identity and Access *listens to*. After: the canvas loses *Events listened to*, `components.puml` still says *listens to*, the 4 `Scenario` tests time out, and the E3 test fails after 4 s: no listener, so no `event_publication` row | the IT only                   |

E3 is the trap from [event listener patterns](../../../event_listener_patterns.md) §4.2. Republish on restart is off in `application.yml`, so that row is never retried.
E5: Modulith 2.1.2 knows a `@DomainEventHandler` type is a listener (`JMoleculesArchitecturallyEvidentType.isEventListener`), but reads the handled event only from Spring listener methods, so the canvas has nothing to list.
`components.puml` keeps *listens to* because the dependency analysis (`DependencyType.forCodeUnit`, 2.2.0 sources) types a parameter dependency as `EVENT_LISTENER` for Spring `@EventListener` **or** jMolecules `@DomainEventHandler` methods. Both outputs are static analysis; only the IT shows that Spring never registers the method.

E4: the throwaway `FAILED`-count test is kept in the [note](J4-domain-events.md#e4-throwaway-test).

---

## 7. Run

```bash
# J4 unit tests
JAVA_HOME="C:/dev/java/jdk-25" mvn test -Dtest='guru/ddd/identityaccess/**/*Test,guru/ddd/collaboration/**/*Test'
# J4 integration test (Failsafe only)
JAVA_HOME="C:/dev/java/jdk-25" mvn verify -Dtest=NONE -Dsurefire.failIfNoSpecifiedTests=false -Dit.test=TenantProvisioningIT
# structure + architecture
JAVA_HOME="C:/dev/java/jdk-25" mvn test -Dtest='ModuleStructureTest,ArchitectureTest'
# everything
JAVA_HOME="C:/dev/java/jdk-25" mvn clean verify
```

---

## 8. Done when

- All J4 unit tests and `TenantProvisioningIT` are green, including your find-out assertion.
- E1–E5 have been run and reverted.
- `mvn clean verify` is green, including `ModuleStructureTest`, `ArchitectureTest`, `EventPublicationRegistryIT` and `SchemaInitializationDefaultIT`.
- The note is written at `docs/iddd/jmolecules/labs/J4-domain-events.md` ([template](../README.md#4-lab-note-template)).
- The review is addressed; commit `JMOL-0004 Domain events`.

---

## 9. Note prompts

1. `@DomainEvent` (annotation) vs `DomainEvent` (type): which did `TenantProvisioned` get, and what would the other change?
2. Find-out: what did `probe.received()` hold, and why? What would `jmolecules-bytebuddy` add to that method, and why is that still not an `@ApplicationModuleListener`?
3. Is an event part of a port? Why an unqualified `@Port` rather than `@PrimaryPort` or `@SecondaryPort`?
4. E3: the application layer is Spring-free, so who opens the transaction in production? Where does that boundary go (J5's REST adapter, a decorator in `config`, …)? What does the stuck `PUBLISHED` row mean?
5. Idempotent receiver: the registry can resubmit an incomplete publication (E4). Why is this listener safe to run twice? What if it inserted a row instead?
6. E2 and §4.3: keep `@NamedInterface` on `TenantId` or rely on `propagate`? Is a Modulith annotation in the domain model Spring coupling?
