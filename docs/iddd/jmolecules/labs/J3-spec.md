# Week J3 · Architecture stereotypes — Spec

* Lay out `identityaccess` hexagonally: `domain.model`, `application`, `port.adapter`.
* Add one secondary port (`TenantRepository`) with an in-memory adapter, and an application service that drives it.
* Assign the jMolecules hexagonal stereotypes, find out what each `VerificationDepth` checks, and make the real model pass `ensureHexagonal(SEMI_STRICT)`.

| Part                                                                                    | Status                                |
|-----------------------------------------------------------------------------------------|---------------------------------------|
| J1 `preferred` → `domain.model.identity`; `annotated`, `typed`, `hybrid` deleted        | done                                  |
| `DomainRules.DOMAIN_MODEL_MUST_NOT_DEPEND_ON_OUTER_LAYERS`                              | done, green                           |
| `ModuleStructureTest`: Modulith defaults + `ensureHexagonal(SEMI_STRICT)`               | done, green (nothing annotated yet)   |
| `TenantRepository`                                                                      | complete, unannotated                 |
| `InMemoryTenantRepository`, `TenantApplicationService`                                  | stubs: TODO J3                        |
| `IdentityAccessCfg`                                                                     | empty: your beans                     |
| `InMemoryTenantRepositoryTest`, `TenantApplicationServiceTest`, `IdentityAccessCfgTest` | red                                   |
| `identityaccess.HexagonalArchitectureTest`                                              | red; 3 green from the start (§3)      |
| Fixtures `guru.ddd.hexagonal..`, `JMoleculesArchitectureRulesTest`, `DomainRulesTest`   | red; `Accepts_…` green from the start |

Base package: `guru.ddd.identityaccess`.
Suggested order: §1–§2 (repository → service → config), then §3 (stereotypes), then §5 (fixtures), then §6 (experiments need the finished model).

| # | Do                                                                                        | Current state                                                                | Turns green                                          |
|---|-------------------------------------------------------------------------------------------|------------------------------------------------------------------------------|------------------------------------------------------|
| 1 | `InMemoryTenantRepository`: 3 methods, rules in §2                                        | stub, 3× `TODO J3`                                                           | `InMemoryTenantRepositoryTest`                       |
| 2 | `TenantApplicationService`: rules in §2                                                   | stub, 4× `TODO J3`                                                           | `TenantApplicationServiceTest`                       |
| 3 | `IdentityAccessCfg`: 2 `@Bean`s (repository and service)                                  | exists, empty                                                                | `IdentityAccessCfgTest`                              |
| 4 | §3: create `package-info.java` for 3 packages; add `@SecondaryPort` to `TenantRepository` | no `package-info` exists yet; `TenantRepository` is complete but unannotated | `HexagonalArchitectureTest`                          |
| 5 | §5: fill in the fixture dependencies under `src/test/java/guru/ddd/hexagonal/`            | 5× `TODO J3`, fixture only                                                   | `JMoleculesArchitectureRulesTest`, `DomainRulesTest` |
| 6 | §6: run E1–E6, then revert each                                                           | needs steps 1–5 done                                                         | —                                                    |
| 7 | Write the note `J3-architecture-stereotypes.md`                                           | not yet written                                                              | —                                                    |

---

## 1. API

| Type                                     | Package                    | API                                                                                                                                 |
|------------------------------------------|----------------------------|-------------------------------------------------------------------------------------------------------------------------------------|
| `TenantRepository` (interface)           | `domain.model.identity`    | `TenantId nextIdentity()`, `void save(Tenant)`, `Optional<Tenant> tenantOfId(TenantId)`                                             |
| `InMemoryTenantRepository` (final class) | `port.adapter.persistence` | implements `TenantRepository`                                                                                                       |
| `TenantApplicationService` (class)       | `application`              | `(TenantRepository)`, `Tenant provisionTenant(String name)`, `Optional<Tenant> tenant(TenantId)`, `void deactivateTenant(TenantId)` |
| `IdentityAccessCfg`                      | `config`                   | `@Bean`s: one `TenantRepository` (the in-memory adapter) and one `TenantApplicationService` wired to it                             |

- The repository is persistence-oriented: `save` after every change, as Spring Data JDBC will need in J5. 
  - IDDD ch 12 compares this with collection-oriented repositories.
- Keep Spring out of `domain` and `application` (`core_Is_Spring_Free`): 
  - wire with `@Bean` methods, not `@Service` / `@Repository`.
- `IdentityAccessCfgTest` uses `@SpringJUnitConfig(IdentityAccessCfg.class)`.
  - `@ApplicationModuleTest` doesn't work in this repo: 
    - it looks for a `@SpringBootApplication` class, which the bootstrap deliberately lacks (NPE in `ModuleTestExecution`).

---

## 2. Rules

**InMemoryTenantRepository**
- `nextIdentity()`: a new random `TenantId` on every call.
- `save`: stores the tenant, or replaces the one with the same id.
- `tenantOfId`: the saved tenant, otherwise empty.
- `null` → `NullPointerException`.

**TenantApplicationService**
- `provisionTenant(name)`: a new **active** `Tenant` with the id from `nextIdentity()`, saved and returned.
  - Name rules are `Tenant`'s (`The tenant name is required.` …); nothing is saved when they fail.
- `tenant(id)`: whatever the repository finds.
- `deactivateTenant(id)`: 
  - unknown id → `IllegalArgumentException("The tenant does not exist.")`, nothing saved; 
  - otherwise deactivate, then `save`.
- `null` argument, constructor included → `NullPointerException`.

The service test spies on the real `InMemoryTenantRepository` (Mockito `spy`) to check `nextIdentity()` and `save`.

---

## 3. Stereotypes (real model, `HexagonalArchitectureTest`)

A jMolecules `stereotype` is the role a piece of code plays 
- The hexagonal stereotypes are expressed only as annotations.

| Where                      | Stereotype          | How                                                              |
|----------------------------|---------------------|------------------------------------------------------------------|
| `domain.model.identity`    | `@Application`      | `package-info.java`                                              |
| `application`              | `@Application`      | `package-info.java`                                              |
| `port.adapter.persistence` | `@SecondaryAdapter` | `package-info.java`                                              |
| `TenantRepository`         | `@SecondaryPort`    | on the type; it takes the type out of its package's `@Application` |
| any other type             | none                | no other type carries a hexagonal annotation                     |

**Must pass:**
- `ensureHexagonal(SEMI_STRICT)`; `ModuleStructureTest` runs it too;
- `ensureHexagonal(STRICT)` flags exactly `TenantRepository` and `InMemoryTenantRepository`;
- `domain..` and `application..` don't depend on `org.springframework..`.

**Green from the start:** `no_Other_Type_Carries_A_Hexagonal_Stereotype`, `model_Satisfies_Semi_Strict`, `core_Is_Spring_Free`. Nothing is annotated yet, so these rules have nothing to reject.

**Why the service is not a `@PrimaryPort`:** 
- under SEMI_STRICT a primary port must not use core (`@Application`) types, and the service takes and returns `Tenant` (E5).
- The primary port arrives with J5's REST adapter.

---

## 4. How `ensureHexagonal` decides

Verified against jmolecules-archunit 0.33.0 (`JMoleculesArchitectureRules`), jmolecules-hexagonal-architecture 2.0.1 and spring-modulith-core 2.1.2.

**Layers:**
- Each stereotype is an ArchUnit layer: 
  - A type belongs to it when the type is (meta-)annotated, or when its **own** package is.
  - Parent packages count only with `StereotypeLookup.defaultLookup().withParentPackageTraversal()`.
- A type-level stereotype beats its package's 
  - For example: `TenantRepository` (`@SecondaryPort`) is not in the `@Application` layer.
- Unannotated types form a layer of their own: 
  - everyone may use them, and nothing checks what *they* use.
- At every depth: 
  - core (`@Application`) may use only ports and unannotated types; 
  - an adapter may be used only by an unqualified `@Adapter` or an unannotated type.
- One bad dependency is reported twice: core may not use the adapter, and the adapter may not be used by core.

**Depth** decides who may use core types:

| Depth         | Secondary port / adapter → core | Primary port / adapter → core | Primary adapter → secondary port |
|---------------|---------------------------------|-------------------------------|----------------------------------|
| `LENIENT`     | allowed                         | allowed                       | allowed                          |
| `SEMI_STRICT` | allowed                         | flagged                       | flagged                          |
| `STRICT`      | flagged                         | flagged                       | flagged                          |

The last column is from the source (`VerificationDepth` Javadoc), not probed.

**Defaults to watch:**
- `ensureHexagonal()` is STRICT; `ensureHexagonal(StereotypeLookup)` is LENIENT.
- `VerificationOptions.defaults()` = `JMoleculesDddRules.all()` + `ensureHexagonal(LENIENT)`. 
  - Layered and onion rules join only when their artifacts are on the classpath.
- `withAdditionalVerifications(..)` **replaces** these defaults; `andAdditionalVerifications(..)` adds to them (E4).

**`DomainRules` backstop:** `DOMAIN_MODEL_MUST_NOT_DEPEND_ON_OUTER_LAYERS` works on package names: 
- nothing in `guru.ddd.*.domain.model..` may use `guru.ddd.*.application..` or `guru.ddd.*.port..`.
- It catches what the annotations miss: 
  - sub-packages, a forgotten `package-info`, E2. `ArchitectureTest` runs it.

**Layered and onion (read only, not on the classpath):** 
- `ensureLayering()` / `ensureLayeringStrict()` (`@DomainLayer` … `@InterfaceLayer`), 
- `ensureOnionSimple()` (`@DomainRing`, `@ApplicationRing`, `@InfrastructureRing`), 
- `ensureOnionClassical()` (`@DomainModelRing` … `@InfrastructureRing`).

---

## 5. Fixtures (`guru.ddd.hexagonal`, `JMoleculesArchitectureRulesTest`, `DomainRulesTest`)

The shells and their stereotypes are given; you add the dependencies marked `TODO J3`.
They are test classes, so Modulith and `ArchitectureTest` never see them.

| Fixture                   | Package (stereotype)                 | You add                               | Flagged by                                        |
|---------------------------|--------------------------------------|---------------------------------------|---------------------------------------------------|
| `Model`                   | `domain.model` (`@Application`)      | nothing                               | —                                                 |
| `ModelRepository`         | `domain.model`, type `@SecondaryPort`| a method that takes a `Model`         | STRICT                                            |
| `InMemoryModelRepository` | `port.adapter` (`@SecondaryAdapter`) | the implementation of that method     | STRICT                                            |
| `ModelQueries`            | `application`, type `@PrimaryPort`   | a method that returns a `Model`       | SEMI_STRICT, STRICT                               |
| `DomainToAdapter`         | `domain.model`                       | a field of type `InMemoryModelRepository` | every depth; `DomainRules`                    |
| `SubPackageToAdapter`     | `domain.model.sub` (none)            | a field of type `InMemoryModelRepository` | only with parent-package traversal; `DomainRules` |

The tests compare the *origin* classes of the violations (`guru.ddd.ArchViolations.originsOf`), not the messages.

---

## 6. Experiments (break, run, observe, revert)

Probed on a reference solution on 2026-11-13. 
Each experiment starts from unbroken code: **revert the previous one first.** 
  - Only E2 builds on E1 (so revert both before E3), and E4 adds J2's E7 on top of unbroken code. 

Run with `mvn clean …`: stale `.class` files in `target/` (e.g. a deleted `package-info`) stay visible to ArchUnit and Modulith.

| #  | Change                                                                                                                                                                                    | Expected                                                                                                                                                                                                     | Caught by                            |
|----|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|--------------------------------------|
| E1 | `Tenant` gets a field of type `InMemoryTenantRepository`                                                                                                                                  | `ModuleStructureTest` red: `Field <…Tenant.…> has type <…InMemoryTenantRepository>` ×4 (LENIENT default + SEMI_STRICT, twice each); `ArchitectureTest` red on `DOMAIN_MODEL_MUST_NOT_DEPEND_ON_OUTER_LAYERS` | Modulith (jMolecules), `DomainRules` |
| E2 | E1, with `@Application` moved from `domain.model.identity` to a new `domain/model/package-info.java`                                                                                      | `ModuleStructureTest` green: `Tenant` is unannotated now; `ArchitectureTest` still red                                                                                                                       | `DomainRules` only                   |
| E3 | `ModuleStructureTest`: `andAdditionalVerifications(ensureHexagonal())`                                                                                                                    | red: 12 messages, all from `TenantRepository` and `InMemoryTenantRepository` using `Tenant` / `TenantId`                                                                                                     | Modulith (STRICT)                    |
| E4 | `ModuleStructureTest`: `withAdditionalVerifications(ensureHexagonal(SEMI_STRICT))`, plus J2's E7 (`List<Task>` in `Product`)                                                              | `ModuleStructureTest` green: Modulith dropped the DDD rules (with `andAdditionalVerifications` it reports E7); agilepm `StereotypesTest` still red                                                           | J2's `StereotypesTest` only          |
| E5 | `@PrimaryPort` on `TenantApplicationService`                                                                                                                                              | `ModuleStructureTest` red: the service's methods use `Tenant` / `TenantId` (SEMI_STRICT); `ensureHexagonal(LENIENT)` alone passes                                                                            | Modulith (SEMI_STRICT)               |
| E6 | `application.yml`: `spring.modulith.detection-strategy: explicitly-annotated`; `identityaccess` swaps `@ApplicationModule` for jMolecules `@Module`; `collaboration` loses its annotation | modules: `agilepm`, `common`, `identityaccess`. `@Module` counts, a bare package doesn't; `ModuleStructureTest` red: `Expected size: 4 but was: 3`                                                           | Modulith module detection            |

Revert E6 too when done.

---

## 7. Run

```bash
# J3 lab
JAVA_HOME="C:/dev/java/jdk-25" mvn test -Dtest='guru/ddd/identityaccess/**,JMoleculesArchitectureRulesTest,DomainRulesTest'
# structure + architecture
JAVA_HOME="C:/dev/java/jdk-25" mvn test -Dtest='ModuleStructureTest,ArchitectureTest'
# everything
JAVA_HOME="C:/dev/java/jdk-25" mvn clean verify
```

---

## 8. Done when

- `InMemoryTenantRepositoryTest`, `TenantApplicationServiceTest`, `IdentityAccessCfgTest`, `HexagonalArchitectureTest`, `JMoleculesArchitectureRulesTest` and `DomainRulesTest` are green.
- E1–E6 have been run and reverted.
- `mvn verify` is green, including `ModuleStructureTest` and `ArchitectureTest`.
- The note is written at `docs/iddd/jmolecules/labs/J3-architecture-stereotypes.md` ([template](../README.md#4-lab-note-template)).
- The review is addressed; commit `JMOL-0003 Architecture stereotypes`.

---

## 9. Note prompts

1. Which depth matches IDDD's layers? What will SEMI_STRICT demand of J5's REST controller, and what may its primary port's signatures use?
2. Package vs type annotations: what did E2 show? Would you turn on `withParentPackageTraversal()`, and how, given that Modulith's defaults use the default lookup?
3. `TenantRepository` lives in the domain and is a `@SecondaryPort`. Is a repository a port? Compare IDDD's Separated Interface and jMolecules' DDD `@Repository`.
4. `DomainRules` vs `ensureHexagonal`: where do they overlap, what does each miss, and would you keep both?
5. E6: jMolecules `@Module` vs Modulith `@ApplicationModule`. How do both differ from an IDDD *Module* (Week 9)?
6. Layered and onion (read only): map `domain.model`, `application` and `port.adapter` onto `@DomainLayer…` and `@DomainRing…`. What would `ensureLayeringStrict()` reject here?
