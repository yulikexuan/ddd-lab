# Week J4 · Domain events

- Spec: [J4-spec.md](J4-spec.md) 
- Tutorials: [event_listener_patterns.md](../../../event_listener_patterns.md) 
- [event_publication_registry.md](../../../event_publication_registry.md) 
- Code: 
  - `guru.ddd.identityaccess.{domain.model.identity,application,port.adapter.messaging}`, 
  - `guru.ddd.collaboration.{application,port.adapter.messaging}` ·
- Tests: `TenantProvisioningIT`, both `HexagonalArchitectureTest`s, `ModuleStructureTest`

Sources read: 
- jmolecules-events 2.0.1 
- jmolecules-bytebuddy 0.33.0 (Maven Central sources; not on this classpath) 
- spring-modulith-core / -docs / -events-api / -events-core / -events-jdbc 2.2.0 
- spring-data-commons 4.2.0.

---

## In my own words

> ½ page: what each piece claims (`DomainEvent`, `@Port` on the event, `@NamedInterface`, `@ApplicationModuleListener` vs `@DomainEventHandler`), and why it matters.

My Answers:
1. `DomainEvent`: 
   - It's a jMolecules `@Stereotype` interface, to mark a domain model as an event happened in the domain 
   - and make it be traceable by domain experts
   - also, it can be associated with state changes in other models
   - Domain Events can stay in a collection held by an aggregate (it's optional)
     - Also, the events are held only until they are published, then cleared.
   - Modulith lists any type that implements it under `Published Events`
2. `@Port`: 
   - It's an unqualified Port annotation
   - Can be used by both of `@PrimaryAdapter` and `@SecondaryAdapter` 
   - the core may only either expose or depend on functionality through Ports
   - It's useful for domain event publishing and listening 
3. `@NamedInterface`: 
   - A Modulith annotation to mark a package or a type as a named interface
     - so other modules are able to access the marked types 
   - The annotation exposes an internal type
   - NamedInterface::propagate: It has defaulted to `true` since 2.0. 
     - Types that appear in the public method signatures of the annotated type, in the same package
4. `@ApplicationModuleListener`: 
   - it's a Modulith annotation
   - it's actually an `Async` Spring `TransactionalEventListener` that runs in a transaction itself.
   - it's used to integrate modules through events
   - After the original app transaction commits, this listener will run a new transaction asynchronously
     - so the original txn and the listener's txn are decoupled
   - Modulith also supports a combination of publication registry (database) 
     - to make sure the event publication does not get lost in case of an app or listener failure
     - The registry is separate from the annotation
       - it comes from events-core plus a store, here events-jdbc
       - By default, it records every AFTER_COMMIT @TransactionalEventListener
       - This app narrows that to @ApplicationModuleListener with spring.modulith.events.registry-trigger-annotation
5. `@DomainEventHandler`: 
   - It's a jMolecules annotation
   - used to mark a method which processes `DomainEvent`
   - it simply does nothing at runtime
     - Spring never calls the method: 
       - the probe received nothing (the find-out test is green), and the real listener got no call in E5.
       - Static tools do count it across modules: in E5, components.puml still showed listens to.
       - With jmolecules-bytebuddy it would gain a plain @EventListener.
       - It would then run synchronously, inside the publisher's transaction, with no registry row. 
       - That is still cross-module, just not decoupled.

---

## What jMolecules checks or generates here

> Rule / converter / generated code, and the proof (test, `javap`).

### Experiments

Re-run on 2026-12-02, each from unbroken code: `mvn clean test` (291 unit tests, baseline all green); 
- the IT with `mvn clean verify -Dit.test=TenantProvisioningIT`.

| #   | Change                                                                                     | Red                                                                                                                                                                                                                                                                                                                                                      | Shows                                                         |
|-----|--------------------------------------------------------------------------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|---------------------------------------------------------------|
| E1  | Remove `@Port` from `TenantProvisioned`                                                    | `ModuleStructureTest` and `both_Modules_Satisfy_Semi_Strict_Together`, 2 messages each: `TenantProvisionedListener.on(..)` *has parameter of type* `TenantProvisioned`, *calls method* `TenantProvisioned.tenantId()`. Also identity `HexagonalArchitectureTest.type_Carries_Its_Own_Stereotype` (`TenantProvisioned annotated @Port`)                    | without `@Port` the event is core; a primary adapter may not use core |
| E2a | Remove `@NamedInterface` from `TenantId`                                                   | nothing (291 green)                                                                                                                                                                                                                                                                                                                                      | `propagate = true` exposes `TenantId` through `tenantId()`    |
| E2b | E2a, then `TenantProvisioned`: `@NamedInterface(value = "identity", propagate = false)`   | `ModuleStructureTest` only: `Module 'collaboration' depends on non-exposed type …TenantId within module 'identityaccess'!` (`TenantProvisionedListener.on(..)` calls `TenantId.id()`)                                                                                                                                                                     | without propagation `TenantId` needs its own exposure         |
| E3  | Kept as `provisioning_Without_A_Transaction_Leaves_The_Publication_Unprocessed`           | — (green: row stays `PUBLISHED`, `completion_attempts` 1, listener never runs)                                                                                                                                                                                                                                                                          | no transaction → no after-commit listener                     |
| E4  | Listener body: `throw new IllegalStateException(..)`                                       | the 4 `Scenario` tests: `ConditionTimeoutException` after 10 s. E3 test green. Throwaway test below green: one row, `FAILED`, attempts 1, `completion_date` NULL                                                                                                                                                                                          | the registry marks `FAILED` outside the listener's transaction |
| E5  | Documenter before/after `@ApplicationModuleListener` → `@DomainEventHandler`; then the IT | Documenter: the only diff is the collaboration canvas losing *Events listened to* (`TenantProvisioned (async)`); `components.puml` unchanged (*listens to*); identityaccess *Published events* unchanged. IT: all 5 red, 4 `Scenario` timeouts, E3 test `Expected size: 1 but was: 0` after 4 s; the log has no `INSERT INTO EVENT_PUBLICATION`        | static analysis counts the method; Spring never registers it  |

- E4, why `FAILED` survives: [event_publication_registry.md](../../../event_publication_registry.md) §5 (2.2.0 sources).
- E5, why the two outputs disagree: spec §6 note under the table.

#### E4 throwaway test

Passes only while the listener throws. It waits on the `FAILED` count because `provisionedTenants` never changes.

```java
@Test
void listener_Failed(Scenario scenario) {

    // Given
    final int failedBefore = failedCount();
    final String listenerId = TenantProvisionedListener.class.getName();

    // When / Then
    scenario.stimulate(() -> this.service.provisionTenant("Acme"))
            .andWaitForStateChange(this::failedCount, count -> count > failedBefore)
            .andVerify((_, tenant) -> assertThat(failedListener(tenant))
                    .singleElement()
                    .satisfies(row ->
                            assertSoftly(softly -> {
                                softly.assertThat(row.get("listener_id"))
                                        .asString()
                                        .contains(listenerId);
                                softly.assertThat(row.get("status"))
                                        .isEqualTo("FAILED");
                                softly.assertThat(row.get("completion_attempts"))
                                        .isEqualTo(1);
                                softly.assertThat(row.get("completion_date"))
                                        .isNull();
                            })));
}

private int failedCount() {
    return this.jdbc.queryForObject(
            "SELECT count(*) FROM event_publication WHERE event_type = ? AND status = 'FAILED'",
            Integer.class,
            TenantProvisioned.class.getName());
}

private List<Map<String, Object>> failedListener(Tenant tenant) {
    return this.jdbc.queryForList("""
            SELECT listener_id, status, completion_attempts, completion_date FROM event_publication
             WHERE event_type = ? AND serialized_event LIKE ?
            """, TenantProvisioned.class.getName(), "%" + tenant.getId().id() + "%");
}
```

---

### Find-out: `@DomainEventHandler` (prompt 2)

> Find-out: 
> - what did `probe.received()` hold, and why? 
> - What would `jmolecules-bytebuddy` add to that method, 
> - and why is that still not an `@ApplicationModuleListener`?

- The probe is a `@TestConfiguration` bean whose `on(TenantProvisioned)` carries only `@DomainEventHandler`; `find_Out_…` asserts `probe.received()` `isEmpty()` and is green.
- Spring turns only `@EventListener` methods (directly or meta-annotated) into listeners; E5 shows the same for the real listener: no call, no registry row.
- jmolecules-bytebuddy 0.33.0, `JMoleculesSpringPlugin`:
  - runs at build time (ByteBuddy Maven plugin); not configured in this `pom.xml`.
  - processes types annotated with `@Component`, Spring `@Service` / `@Repository`, or jMolecules `@Service` / `@Repository` / `@Factory` (`matches`).
  - on those, adds `@EventListener` to `@DomainEventHandler` methods, and `@DomainEventHandler` to `@EventListener` methods (`METHOD_ANNOTATIONS`).
- `TenantProvisionedListener` carries none of those type annotations; `CollaborationCfg` wires it with `@Bean`.
- `@ApplicationModuleListener` = `@Async` + `@Transactional(REQUIRES_NEW)` + `@TransactionalEventListener` (spec §4.4); `application.yml` records registry rows only for `registry-trigger-annotation: …ApplicationModuleListener`.

My Answers:
1. `probe.received()` held nothing
   - `@DomainEventHandler` is only a marker
   - Spring Framework registers a method as a listener only if it carries `@EventListener` (directly or meta-annotated)
2. At build time, `jmolecules-bytebuddy` would add `@EventListener` to the `@DomainEventHandler` method
   - That happens only on classes the plugin processes
   - and the plugin isn't configured in this project
3. Even then, it's still not `@ApplicationModuleListener`
   - It's not `@Async`, it runs synchronously, on the publisher's thread
   - It's not `@TransactionalEventListener`, it runs when the event is published, inside the publisher's transaction, not after that transaction commits 
   - No `@Transactional(REQUIRES_NEW)`: it gets no transaction of its own
   - No registry row: the registry only records after-commit transactional listeners 
     - and this app narrows that further to `@ApplicationModuleListener` 
   - Net effect: the two modules stay coupled in one unit of work, with no delivery guarantee 

---

### Idempotent receiver (prompt 5)

> Idempotent receiver: the registry can resubmit an incomplete publication (E4). 
> Why is this listener safe to run twice? What if it inserted a row instead?

- Resubmission claims a row with `STATUS = 'RESUBMITTED', COMPLETION_ATTEMPTS = COMPLETION_ATTEMPTS + 1` and invokes the listener again ([registry](../../../event_publication_registry.md) §5).
- Here nothing resubmits automatically: `republish-outstanding-events-on-restart: false`, 
  - and no code calls `FailedEventPublications.resubmit(..)` (registry §4.2.3).
- `InMemoryProvisionedTenants.register` is a set add: registering an id twice counts once (spec §2, `InMemoryProvisionedTenantsTest`). 
  - It lives in memory, registering an id twice counts once.
- On success the completion is written in the listener's own transaction, at `beforeCommit` (registry §5, step 4a).

My Answers:
1. Why this listener is safe to run twice
   - Nothing resubmits automatically here: `republish-outstanding-events-on-restart: false`, and no code calls `FailedEventPublications`
     - But delivery is at-least-once, so the listener must survive a rerun anyway
   - `InMemoryProvisionedTenants.register` is a set add: a second run leaves the same state, so the listener is idempotent
   - The set lives in memory, outside the listener's transaction
     - If that transaction fails after `register(..)`, the id stays registered while the publication is marked `FAILED`
     - A resubmit registers it again: harmless only because it's a set
2. If it inserted a row instead
   - Same database, inside the listener's transaction: the insert and the `COMPLETED` update commit or roll back together (2.2+), so a rerun starts from a clean slate
   - Still not safe in general:
     - When completion can't join (`completion: in-interceptor`, no transaction, read-only), a crash between the insert's commit and the completion re-delivers on top of the committed row ➡️ a duplicate row, or a unique-key violation that fails every retry
     - A write outside the listener's transaction (another datasource, a remote call) repeats on every re-delivery
   - Fix: make the insert idempotent: unique key on the tenant id + `INSERT … ON CONFLICT DO NOTHING`, or a processed-events table written in the same transaction
   - Source: [event_listener_patterns.md](../../../event_listener_patterns.md) §5.1, "Completion joins your listener's transaction"

---

## Choices I made

> Annotation vs type, keep vs drop, and why.

### `@DomainEvent` vs `DomainEvent` (prompt 1)

> `@DomainEvent` (annotation) vs `DomainEvent` (type): which did `TenantProvisioned` get, and what would the other change?

|                             | `org.jmolecules.event.types.DomainEvent`                                                                                      | `org.jmolecules.event.annotation.DomainEvent`                                                         |
|-----------------------------|-------------------------------------------------------------------------------------------------------------------------------|-------------------------------------------------------------------------------------------------------|
| Kind                        | marker interface                                                                                                              | type annotation, attributes `namespace`, `name`                                                       |
| Used here as a static type  | `List<DomainEvent> Tenant.domainEvents()`, `EventPublisher.publish(DomainEvent)`, `SpringEventPublisher.publish(DomainEvent)` | —                                                                                                     |
| Modulith *Published events* | detected: `implement(DOMAIN_EVENT)`                                                                                           | detected: `isAnnotatedInTypeHierarchyWith(AT_DOMAIN_EVENT)` (`ApplicationModule.findPublishedEvents`) |

- identityaccess canvas (E5 runs): *Published events: `TenantProvisioned` created by `Tenant.provision(…)`*.

My Answers:
1. `TenantProvisioned` implements `DomainEvent` interface
2. What the annotation would change here: 
   - Tenant.domainEvents() and EventPublisher.publish(..) would lose their common type
   - They would have to accept `Object`, so the compiler could no longer stop non-events from being published 
   - In return you'd get namespace and name, which mostly matter once events leave the app

---

### Is an event part of a port? (prompt 3)

> Is an event part of a port? Why an unqualified `@Port` rather than `@PrimaryPort` or `@SecondaryPort`?

Access lists at SEMI_STRICT, from the E1 message (jmolecules-archunit 0.33.0):

| Layer               | May only access                                                                       |
|---------------------|---------------------------------------------------------------------------------------|
| Application (core)  | Primary port, Secondary port, Port (unqualified), unannotated                         |
| Primary port        | Port (unqualified), Secondary port, unannotated                                       |
| Secondary port      | Port (unqualified), Application, unannotated                                          |
| Port (unqualified)  | Port, Primary port, Secondary port, unannotated                                       |
| Primary adapter     | Primary port, Port (unqualified), Adapter (unqualified), unannotated                  |
| Secondary adapter   | Secondary port, Port (unqualified), Adapter (unqualified), Application, unannotated   |

- Access within the same layer is always allowed ("Architecture annotations" omitted above).
- Who uses the event: `Tenant` (core) creates it; `TenantProvisionedListener` (primary adapter) takes it as a parameter and calls `tenantId()`.
- A type-level stereotype beats its package's (J3); without one the event is core (E1).

My Answers:

1. Yes, an event is part of a port 
   - the event is created inside the core (Tenant) and used outside it, by the listener in collaboration
   - Without @Port the event counts as core, 
   - and the listener (a primary adapter) is not allowed to use core types. 
   - That's what E1 showed.
2. Unqualified port can be accessed by both of primary adapter and secondary adapter
   - A primary port is how the outside drives the app
   - A secondary port is what the app needs from outside and an adapter implements it
   - The event is neither
     - It is data that flows out of `identityaccess` through `EventPublisher` and in to collaboration, where it drives the listener
     - One type is used in both directions, so it gets the unqualified @Port.

---

### Exposure: `@NamedInterface` on `TenantId` vs `propagate` (prompt 6)

> E2 and §4.3: keep `@NamedInterface` on `TenantId` or rely on `propagate`? Is a Modulith annotation in the domain model Spring coupling?

- E2a: green without `@NamedInterface` on `TenantId`; E2b: red as soon as `propagate = false`.
- IntelliJ's Spring Modulith inspection flags types exposed by an unnamed type-level `@NamedInterface`; named, IDE and `ModuleStructureTest` agree (spec §4.2, probed 2026-12-01).
- `core_Is_Spring_Free` allows annotations from exactly `org.springframework.modulith` ("Spring, except Modulith's API annotations"); decided 2026-11-24 (spec §4.3).

My Answers:
1. I prefer to keep `@NamedInterface` on `TenantId`
   - It's explicit: TenantId stays exposed even if the event's signature changes
   - It still works if someone sets propagate = false 
   - It also covers future events or modules that use TenantId.
   - Cost: one more Modulith import in the domain model 
2. Yes, at compile time, no at runtime 
   - Compile time: yes. Domain classes import `org.springframework.modulith.NamedInterface`
   - Runtime: no. The annotation is pure metadata 
     - Only Modulith's checks and documentation read it, 
     - and the JVM simply ignores annotations whose class is missing at runtime
     - jMolecules annotations work the same way
     - The decision: this coupling was accepted on purpose
     - that's why core_Is_Spring_Free allows org.springframework.modulith

---

### Who opens the transaction (prompt 4)

> E3: the application layer is Spring-free, so who opens the transaction in production? 
> Where does that boundary go (J5's REST adapter, a decorator in `config`, …)? 
> - if the service can't start a transaction itself, which piece of code should?
> What does the stuck `PUBLISHED` row mean?

- `TenantApplicationService` has no `@Transactional`; `core_Is_Spring_Free` keeps it that way.
- In the IT, `scenario.stimulate(..)` runs the call in a transaction (spec §4.4); the E3 test calls the service directly.
- E3: the registry row is written (`PUBLISHED`, attempts 1) but the after-commit listener never runs; republish on restart is off, so the row is never retried ([event_listener_patterns.md](../../../event_listener_patterns.md) §4.2).

My Answers:
1. No one opens the transaction in prod yet
   - Nothing in `src/main` calls `provisionTenant`; J5's REST caller will need one
   - In the IT, `scenario.stimulate(..)` runs the call in a transaction
2. The boundary goes outside the service: a decorator in `identityaccess.config`
   - A Spring bean wraps `TenantApplicationService` and runs each call in a `TransactionTemplate`
   - Every caller (REST, messaging, jobs) gets a transaction; the service stays Spring-free
   - Not `@Transactional` on the service: `core_Is_Spring_Free` forbids it
   - Alternatives: 
     - the J5 REST adapter opens it (simpler, but every caller must remember), 
     - or a Spring-free `UnitOfWork` port the service calls, implemented with `TransactionTemplate` (explicit, but changes the service)
   - J5: narrow the Spring-free rule to `domain..`, then `@Transactional` on the service
3. `PUBLISHED` = registered for the listener, not completed yet
   - In E3 it is stuck: no transaction ➡️ no commit ➡️ the after-commit listener never runs
   - Nothing retries it: republish on restart is off, no code calls `FailedEventPublications`, no staleness monitor configured
   - So the event is recorded but collaboration never gets it, and nobody is told: a silent loss

---

## Open questions

> What is still unclear or disputed.

