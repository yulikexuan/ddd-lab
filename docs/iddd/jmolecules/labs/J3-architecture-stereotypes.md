# Week J3 · Architecture stereotypes

Spec: [J3-spec.md](J3-spec.md) · Tutorial: [hexagonal_architecture.md](../hexagonal_architecture.md) ·
Code: `guru.ddd.identityaccess.{domain.model.identity,application,port.adapter.persistence}` ·
Fixtures: `guru.ddd.hexagonal`, `JMoleculesArchitectureRulesTest`, `DomainRulesTest`

Sources read: jmolecules-archunit 0.33.0, jmolecules-ddd and jmolecules-hexagonal-architecture 2.0.1,
spring-modulith-core 2.1.2.

---

## In my own words

> ½ page: what each hexagonal stereotype claims (`@Application`, `@PrimaryPort` / `@SecondaryPort`,
> `@PrimaryAdapter` / `@SecondaryAdapter`), and why it matters.

My Answers:

1. `@Application` claims the core of hexagonal architecture: the domain model and the application services
   - the core never references adapters; it only exposes or depends on functionality through ports
   - ports are not part of the core: a type-level `@PrimaryPort` / `@SecondaryPort` beats the package's `@Application` (`TenantRepository`)
   - an application service may implement a primary port, but must not carry `@PrimaryPort` itself (E5)
2. `@PrimaryPort` claims the driving port or the driving edge of the core of hexagonal architecture
   - an application service normally implements the primary port
   - primary adapters have references to primary ports
3. `@SecondaryPort` claims the driven port or the driven edge of the core of hexagonal architecture
   - secondary adapters implement secondary ports
   - the core has references to secondary ports: application services and domain services. 
   - Aggregates may by the rule, but IDDD keeps repositories out of them (ch. 10)
4. `@PrimaryAdapter` claims our own code at the outer edge that turns outside input (HTTP request, broker message) into calls on primary ports
   - at SEMI_STRICT it reaches the core only through primary ports
5. `@SecondaryAdapter` claims our own code that implements a secondary port with a specific technology (database, broker, email, third-party service) and so supports the core
   - here: `InMemoryTenantRepository`

**Why it matters:** the stereotypes are claims ArchUnit can check. 
- `ensureHexagonal` turns them into allowed dependencies: 
  - core → adapter fails at every depth (E1), and the depth decides how much core the ports and adapters may use (E3, E5).

---

## What jMolecules checks or generates here

> Rule / converter / generated code, and the proof (test, `javap`).

### Experiments

Re-run on 2026-11-19, each from unbroken code, with `mvn clean test` (247 tests, baseline all green).

| #   | Change                                                                                                   | Red                                                                                                                                                                                                             | Shows                                                      |
|-----|----------------------------------------------------------------------------------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|------------------------------------------------------------|
| E1  | `Tenant` gets a field of type `InMemoryTenantRepository`                                                 | `ArchitectureTest` (`DOMAIN_MODEL_MUST_NOT_DEPEND_ON_OUTER_LAYERS`); `ModuleStructureTest` (4×); `HexagonalArchitectureTest`: `model_Satisfies_Semi_Strict` (2×), `strict_Flags_Only_…` (extra origin `Tenant`) | every depth catches core → adapter                         |
| E2  | E1, with `@Application` moved to `domain/model/package-info.java`                                        | `ArchitectureTest`; identity `StereotypesTest.package_Carries_The_Stereotype`; `strict_Flags_Only_…` (STRICT now flags nothing: `[]`). `ModuleStructureTest` green                                              | `Tenant` and `TenantId` lost their stereotype              |
| E3  | `ModuleStructureTest`: `ensureHexagonal()`                                                               | `ModuleStructureTest` only, 12 messages: 4 from `TenantRepository`'s signatures, 8 from `InMemoryTenantRepository` (signatures, `tenants` field ×2, calls to `TenantId.of` and `Tenant.getId`)                  | the no-arg overload is STRICT                              |
| E4a | J2's E7 (`List<Task>` in `Product`), `and…` unchanged                                                    | `ModuleStructureTest` and agilepm `StereotypesTest` (rule 1, `all()`): `Field g.d.a.d.m.p.Product.tasks is of type List and declared to be used from aggregate BacklogItem!`                                    | contrast run for E4                                        |
| E4  | E7 + `withAdditionalVerifications(ensureHexagonal(SEMI_STRICT))`                                         | agilepm `StereotypesTest` only. `ModuleStructureTest` green                                                                                                                                                     | `with…` drops `JMoleculesDddRules.all()`; J2's guard stays |
| E5  | `@PrimaryPort` on `TenantApplicationService`                                                             | `ModuleStructureTest` (6: each method's use of `Tenant` / `TenantId`); identity `StereotypesTest.no_Other_Type_Carries_A_Hexagonal_Stereotype`; `HexagonalArchitectureTest` (both depth tests)                  | SEMI_STRICT: a primary port must not use core              |
| E5b | E5, with `ModuleStructureTest` on `defaults()` only                                                      | as E5, minus `ModuleStructureTest`                                                                                                                                                                              | LENIENT lets a primary port use core                       |
| E6  | `detection-strategy: explicitly-annotated`; `identityaccess` → `@Module(name = …)`; `collaboration` bare | `ModuleStructureTest` only: `Expected size: 4 but was: 3 in: ["common", "agilepm", "identityaccess"]`. `verify()` itself passes                                                                                 | only annotated packages are modules; `@Module` counts      |

- E1 has 4 messages: 
  - one bad dependency breaks two constraints: 
    - "core may only access …" 
    - "secondary adapter may only be accessed by …" 
  - and two rules run (Modulith's LENIENT default + `ModuleStructureTest`'s SEMI_STRICT).
- E5 has each message once: only the primary port's "may only access" constraint fails.
- Beyond the spec's table: E1, E2 and E5 also turn J3's own guard tests red.

---

### `DomainRules` vs `ensureHexagonal` (prompt 4)

> `DomainRules` vs `ensureHexagonal`: where do they overlap, what does each miss, and would you keep both?

| Dependency                                                                              | `DomainRules`                                  | `ensureHexagonal`                                                          | Evidence                          |
|-----------------------------------------------------------------------------------------|------------------------------------------------|----------------------------------------------------------------------------|-----------------------------------|
| annotated core type in `domain.model` → adapter                                         | flagged                                        | flagged, every depth                                                       | E1                                |
| unannotated `domain.model` type → adapter (moved / missing `package-info`, sub-package) | flagged                                        | not flagged                                                                | E2, fixture `SubPackageToAdapter` |
| `domain.model` → `application`                                                          | flagged                                        | not flagged: both are `@Application`, and access within a layer is allowed | rule source                       |
| `application` → adapter                                                                 | not checked: origins are `domain.model..` only | flagged, every depth: core may only use ports and unannotated types        | rule source                       |
| secondary port / adapter signatures use core                                            | not checked                                    | STRICT                                                                     | E3                                |
| primary port signatures use core                                                        | not checked                                    | SEMI_STRICT, STRICT                                                        | E5                                |

- `DomainRules` matches package names; `ensureHexagonal` matches stereotypes.
- `ArchitectureTest` runs `DomainRules`; Modulith runs `ensureHexagonal` (LENIENT by default, plus `ModuleStructureTest`'s
  SEMI_STRICT).

My Answers:
1. Overlap: 
   - Annotated core type in `domain.model` cannot refer to adapters, both of `DomainRules` and `ensureHexagonal` forbid it. 
2. `DomainRules` misses: 
   - an application service refers to any adapter
   - Secondary Ports and Adapters refer to the core (only STRICT flags it; SEMI_STRICT allows it, and `TenantRepository` relies on it)
   - Primary Ports refer to the core (SEMI_STRICT or stricter; Modulith's LENIENT default allows it)
3. `ensureHexagonal` misses: 
   - unannotated `domain.model` types refer to adapters
   - `domain.model` refer to `application` 
4. Would you keep both? 
   - Yes, I keep both of course
     - because they complement each other
     - `DomainRules` matches package names, so a missing or moved package-info can't hide a violation
     - `ensureHexagonal` matches stereotypes, so it covers application, ports and adapters. Both are cheap to run.
   - Both already run:
     - `ArchitectureTest` runs `DomainRules` through `ArchTests.in(DomainRules.class)`
     - `ModuleStructureTest` runs `ensureHexagonal(SEMI_STRICT)`:
       - `modules.verify(VerificationOptions.defaults().andAdditionalVerifications(ensureHexagonal(SEMI_STRICT)));`

---

### Package vs type annotations (prompt 2)

> Package vs type annotations: what did E2 show? Would you turn on `withParentPackageTraversal()`, and how, given that Modulith's defaults use the default lookup?

- `StereotypeLookup.defaultLookup()`: the type, its meta-annotations, then its **own** package.
  A type-level stereotype beats the package's (`TenantRepository`).
- `withParentPackageTraversal()` (since 0.30) also searches parent packages. Javadoc on why it is off by default:
  "to be able to freely reassign stereotypes to types in nested packages."
- Modulith builds its default `ensureHexagonal(LENIENT)` with the default lookup (`Types.JMoleculesTypes.getRules()`).
  `VerificationOptions` has no lookup setting: only `defaults()`, `with…`, `and…`, `withoutAdditionalVerifications()`.
- A traversing rule is `ensureHexagonal(depth, StereotypeLookup.defaultLookup().withParentPackageTraversal())`.
  - With `and…` it runs next to the default LENIENT rule.
  - With `with…` it also drops `JMoleculesDddRules.all()` (E4).

My Answers:

1. What did E2 show? 
   - E1: Without moving `@Application` to `domain/model/package-info.java`, `ModuleStructureTest (DomainRules)`, `HexagonalArchitectureTest`, and `DomainRules` failed
   - E2: With moving `@Application` to `domain/model/package-info.java`, `ModuleStructureTest` passes, and `ArchitectureTest` & `HexagonalArchitectureTest` stay red. 
   - So `Tenant` lost its stereotype check 
   - `Tenant` and `TenantId` lost the `@Application` stereotype itself.
   - The default lookup reads only the type's own package, and `domain.model` is a parent package.
   - Once they're unannotated, every `ensureHexagonal` depth ignores them, so STRICT returns [].
     - TenantRepository keeps @SecondaryPort because it's on the type.
   - The takeaway: 
     - A package stereotype covers its own package only. 
     - Moving it up one level silently removes the stereotype, so `ensureHexagonal` gives a false green
2. Would you turn on `withParentPackageTraversal()`, and how, given that Modulith's defaults use the default lookup?
   - I would not turn on `withParentPackageTraversal()` 
   - How to turn on `withParentPackageTraversal()`? 
     - add a second rule in `ModuleStructureTest` with 
     - `andAdditionalVerifications(ensureHexagonal(SEMI_STRICT, defaultLookup().withParentPackageTraversal())).`
     - The lookup walks up and stops at the nearest package that has this stereotype or a competing one.
---

### Layered and onion (prompt 6, read only)

> Layered and onion (read only): map `domain.model`, `application` and `port.adapter` onto `@DomainLayer…` and `@DomainRing…`. What would `ensureLayeringStrict()` reject here?

Each layer and the only layers allowed to use it (`JMoleculesArchitectureRules`):

| Rule                     | Layer: may only be used by                                                                                                              |
|--------------------------|-----------------------------------------------------------------------------------------------------------------------------------------|
| `ensureLayering()`       | Interface: nobody · Application: Interface · Domain: Application, Interface · Infrastructure: Domain, Application, Interface           |
| `ensureLayeringStrict()` | Interface: nobody · Application: Interface · Domain: Application · Infrastructure: Domain                                               |
| `ensureOnionSimple()`    | Infrastructure: nobody · Application: Infrastructure · Domain: Application, Infrastructure                                              |
| `ensureOnionClassical()` | Infrastructure: nobody · ApplicationService: Infrastructure · DomainService: ApplicationService, Infrastructure · DomainModel: DomainService, ApplicationService, Infrastructure |

- Layered puts Infrastructure at the bottom (the others use it); onion puts it outermost (nobody uses it).
- Annotations:
  - `layered`: `@InterfaceLayer`, `@ApplicationLayer`, `@DomainLayer`, `@InfrastructureLayer`
  - `onion.simplified`: `@ApplicationRing`, `@DomainRing`, `@InfrastructureRing`
  - `onion.classical`: `@ApplicationServiceRing`, `@DomainServiceRing`, `@DomainModelRing`, `@InfrastructureRing`
- Modulith adds `ensureLayering()` and both onion rules to its defaults only when those annotations are on the classpath
  (`Types.JMoleculesTypes.getRules()`); here they aren't.
- `identityaccess` dependencies today:
  - `application` → `domain.model.identity` (`Tenant`, `TenantId`, `TenantRepository`)
  - `port.adapter.persistence` → `domain.model.identity` (implements `TenantRepository`; uses `Tenant`, `TenantId`)
  - `config` → `application`, `port.adapter.persistence` (wiring; `config` is unannotated)

My Answers: ignored for now

---

## Choices I made

### Verification depth (prompt 1)

> Which depth matches IDDD's layers? What will SEMI_STRICT demand of J5's REST controller, and what may its primary port's signatures use?

`VerificationDepth` Javadoc:

- LENIENT: "Allows access to non-port application code from primary and secondary adapters and ports. Also, primary
  adapters are allowed to refer to secondary ports directly."
- SEMI_STRICT: "Allows access to non-port application code from secondary but not primary adapters and ports."
- STRICT: "Does not allow access to non-port application code from any adapters."

What each layer may use at SEMI_STRICT (`ensureHexagonal(depth, lookup)`; E1 prints the same list):

| Layer                 | May use (besides jMolecules annotations and unannotated types)                  |
|-----------------------|---------------------------------------------------------------------------------|
| Primary adapter       | primary port, unqualified port, unqualified adapter                             |
| Primary port          | secondary port, unqualified port                                                |
| Secondary adapter     | secondary port, unqualified port, unqualified adapter, core (`@Application`)    |
| Secondary port        | unqualified port, core                                                          |
| Core (`@Application`) | primary port, secondary port, unqualified port                                  |

- Primary and secondary adapters may be used only by unqualified adapters and unannotated types.
- This repo: the model passes SEMI_STRICT; STRICT flags the secondary port and its adapter (E3); the service as a
  `@PrimaryPort` fails SEMI_STRICT (E5).

My Answers:

Which depth matches IDDD's layers? 
- I think `SEMI_STRICT` matches IDDD's layers
- `STRICT` is too strict: An IDDD repository implementation has to use the aggregates it stores, and E3 produced 12 violations because of that.
- `LENIENT` is too loose: It lets a primary adapter call secondary ports directly.

What will `SEMI_STRICT` demand of J5's REST controller, and what may its primary port's signatures use?
- J5's REST controller should have annotation `@PrimaryAdapter` 
  - the controller must refer to a primary port. 
  - At SEMI_STRICT a primary adapter may use only primary ports, unqualified ports and unqualified adapters
  - The controller also cannot refer to `Tenant` or `TenantId`, which is the domain model
- It's primary ports cannot refer to the core. 
  - it's primary ports signatures can use
    - JDK types such as String and UUID
    - unannotated types, such as command and DTO records, as long as they don't sit in an @Application package
    - secondary ports and unqualified ports

---

### Is a repository a port? (prompt 3)

> `TenantRepository` lives in the domain and is a `@SecondaryPort`. 
> Is a repository a port? Compare IDDD's Separated Interface and jMolecules' DDD `@Repository`.

- Here: `TenantRepository` (interface) in `domain.model.identity`, `@SecondaryPort` on the type;
  `InMemoryTenantRepository` in `port.adapter.persistence` (`@SecondaryAdapter` package); `IdentityAccessCfg` wires them.
- jMolecules DDD `@Repository` (types only) and `Repository<T extends AggregateRoot<T, ID>, ID extends Identifier>` are
  `@Stereotype(priority = 0)` with no `@Port` meta-annotation, so `ensureHexagonal` doesn't treat a DDD repository as
  a port.
- `@SecondaryPort` is meta-annotated `@Port` and targets packages and types.
- The DDD and hexagonal stereotypes are independent; one type can carry both.

My Answers:

A repository interface is a secondary port. its different implementations are secondary adapters 
- jMolecules `@Repository`: 
  - it isn't meta-annotated `@Port`, so `ensureHexagonal` doesn't treat a DDD repository as a port
  - A repository counts as a port for the checks only because you also put `@SecondaryPort` on it.
  - The two stereotypes answer different questions: 
    - the DDD one says what the type is: collection-like access to aggregates
    - the hexagonal one says where it sits: an outbound port
    - One type can carry both

---

### Module detection (prompt 5)

> E6: jMolecules `@Module` vs Modulith `@ApplicationModule`. 
> How do both differ from an IDDD *Module* (Week 9)?

- `spring.modulith.detection-strategy`:
  - `direct-sub-packages` (default): every direct sub-package of the root is a module; `@ApplicationModule` only adds metadata.
  - `explicitly-annotated`: only packages, at any depth, annotated with `@ApplicationModule` or jMolecules `org.jmolecules.ddd.annotation.Module`.
  - `ApplicationModuleDetectionStrategyLookup` reads the property through Boot's config-data loader, so a plain `ApplicationModules.of(..)` sees `application.yml` (E6).
- How Modulith reads each annotation (`ApplicationModuleInformationFactory`, `Types.JMoleculesTypes`):

| Attribute            | `@ApplicationModule`  | jMolecules `@Module`  |
|----------------------|-----------------------|-----------------------|
| Display name         | `displayName`         | `name`, else `value`  |
| Identifier           | `id`                  | `id`                  |
| Allowed dependencies | `allowedDependencies` | none: unrestricted    |
| Open module          | `type = OPEN`         | none: always closed   |

- Both on one package: `@Module` supplies the display name, allowed dependencies and open/closed;
  `@ApplicationModule`'s are ignored.
- Decision (2026-11-19): keep `direct-sub-packages`.
  - Under `explicitly-annotated`, a new package without an annotation silently drops out of module verification.
  - Under the default it becomes a module, and `ModuleStructureTest`'s exact module list goes red.
  - Revisit if modules move below `guru.ddd`'s direct children (e.g. Week 9).

My Answers:

---

## Open questions

> What is still unclear or disputed.
