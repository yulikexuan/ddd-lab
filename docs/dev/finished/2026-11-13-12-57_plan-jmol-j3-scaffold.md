# Plan — scaffold jMolecules Week J3 (architecture stereotypes — `identityaccess`)

Decisions: promote J1 `preferred` · secondary port `TenantRepository` in the domain + in-memory adapter + app service ·
rewrite `DOMAIN_ACCESSING_RULE` as a package rule · real model passes `ensureHexagonal(SEMI_STRICT)` · branch `week-j03`
off `week-j02` · empty stubs, you fill them.

## Verified facts (probe 2026-11-13, removed; jmolecules-archunit 0.33.0, hexagonal 2.0.1, spring-modulith 2.1.2)

- `ensureHexagonal()` = STRICT; `ensureHexagonal(StereotypeLookup)` = LENIENT; `VerificationOptions.defaults()` adds `ensureHexagonal(LENIENT)`.
- Probe (`@Application` package, `@SecondaryPort` type inside it, `@SecondaryAdapter` package):
  - core → adapter flagged at every depth (2 details per dependency);
  - STRICT also flags port → core type and adapter → core type; LENIENT and SEMI_STRICT don't;
  - class in a sub-package of the `@Application` package → adapter: not flagged (no parent traversal by default);
  - unannotated class → adapter: not flagged.
- Source only: SEMI_STRICT flags `@PrimaryPort` → `@Application`; a type-level port/adapter annotation excludes the type from its package's `@Application` layer; `StereotypeLookup.defaultLookup().withParentPackageTraversal()` opts in.
- `withAdditionalVerifications(..)` **replaces** the defaults (drops `JMoleculesDddRules.all()`); `andAdditionalVerifications(..)` appends. `verify()` runs once per `ApplicationModules`.
- `@ApplicationModuleTest` requires a `@SpringBootApplication` class → NPE with our bootstrap. Use `@SpringJUnitConfig(IdentityAccessCfg.class)`.
- `spring.modulith.detection-strategy` (`direct-sub-packages` default | `explicitly-annotated`: `@ApplicationModule` or jMolecules `@Module`), read from `application.yml`.

## Step 0 — housekeeping (Claude, before stubs; `mvn test` green after it)

- Branch `week-j03`.
- `git mv` `identity.preferred` → `identityaccess.domain.model.identity` (main + test); fix package lines / `//:` headers.
- Delete `identity.{annotated,typed,hybrid}` (main + test), the test `Preferred_Model_Does_Not_Depend_On_The_Other_Identity_Models`, and the J1 exclusion in `DddRules.AGGREGATE_ROOTS_MUST_BE_TYPED`.
- `DomainRules`: `DOMAIN_MODEL_MUST_NOT_DEPEND_ON_OUTER_LAYERS` — no class in `guru.ddd.*.domain.model..` depends on `guru.ddd.*.application..` or `guru.ddd.*.port..`; empty selection fails.
- `ModuleStructureTest`: `verify(VerificationOptions.defaults().andAdditionalVerifications(ensureHexagonal(SEMI_STRICT)))`.
- `CLAUDE.md` known gaps, `jmolecules/README.md` J3 lab line: match the above.

## Layout

```
main  guru.ddd.identityaccess.domain.model.identity     Tenant, TenantId, FullName, TenantRepository
      guru.ddd.identityaccess.application               TenantApplicationService
      guru.ddd.identityaccess.port.adapter.persistence  InMemoryTenantRepository
      guru.ddd.identityaccess.config                    IdentityAccessCfg (beans: yours)
test  ...identityaccess                                 HexagonalArchitectureTest (real model)
      ...identityaccess.application                     TenantApplicationServiceTest
      ...identityaccess.port.adapter.persistence        InMemoryTenantRepositoryTest
      ...identityaccess.config                          IdentityAccessCfgTest (@SpringJUnitConfig)
      guru.ddd.hexagonal.{domain.model[.sub],application,port.adapter}   fixture shells + annotated package-info
      guru.ddd                                          JMoleculesArchitectureRulesTest, DomainRulesTest
docs  docs/iddd/jmolecules/labs/J3-spec.md
```

## Stubs (bodies throw `UnsupportedOperationException("TODO J3")`; no hexagonal annotations, no package-info)

| Type                                 | API                                                                                                    |
|--------------------------------------|--------------------------------------------------------------------------------------------------------|
| `TenantRepository` (interface)       | `TenantId nextIdentity()`, `void save(Tenant)`, `Optional<Tenant> tenantOfId(TenantId)`                |
| `InMemoryTenantRepository` (final)   | implements it                                                                                          |
| `TenantApplicationService`           | `(TenantRepository)`, `Tenant provisionTenant(String name)`, `Optional<Tenant> tenant(TenantId)`, `void deactivateTenant(TenantId)` |

Rules: new random id per `nextIdentity()`; `save` stores/replaces by id; `provisionTenant` → active, saved; `deactivateTenant`
unknown id → `IllegalArgumentException("The tenant does not exist.")`, else deactivate + `save`; `null` → NPE.

## Failing tests

- Repository / service: rules above (service against a Mockito spy of the in-memory adapter; no other mocks).
- `IdentityAccessCfgTest`: one `TenantRepository` bean (`InMemoryTenantRepository`); service bean wired to it.
- `HexagonalArchitectureTest`: `@Application` on `domain.model.identity` + `application` packages, `@SecondaryAdapter` on
  `port.adapter.persistence`, `@SecondaryPort` on `TenantRepository` type; SEMI_STRICT passes (green from start); STRICT
  flags only `TenantRepository` and `InMemoryTenantRepository`; core is Spring-free.
- `JMoleculesArchitectureRulesTest` (fixtures; you add the dependencies): LENIENT flags `DomainToAdapter`; SEMI_STRICT adds a
  `@PrimaryPort` using `Model`; STRICT adds port/adapter using `Model`; no-arg == STRICT; `SubPackageToAdapter` flagged only
  with `withParentPackageTraversal()`.
- `DomainRulesTest`: new rule flags both breakers (incl. the sub-package one jMolecules misses), passes the clean fixtures.

## Spec (`J3-spec.md`, J2 format)

Goal, status, API, rules, stereotype placement, depth table, fixtures, experiments, run, done when, note prompts.
Experiments: E1 `Tenant` → adapter (Modulith + `ArchitectureTest` red) · E2 `@Application` on parent `domain.model` (E1
escapes jMolecules) · E3 `ensureHexagonal()` in `ModuleStructureTest` (red) · E4 `withAdditionalVerifications` + J2's E7
(passes: DDD rules dropped) · E5 `@PrimaryPort` on the service (SEMI_STRICT red, LENIENT green) · E6
`explicitly-annotated` + jMolecules `@Module` swap, then remove it (3 modules).

## Verify

- Probe E2 and E6 before writing them as facts; revert.
- `mvn test-compile` green; `mvn test`: only new J3 tests red, for the right reason; moved J1, J2, `ModuleStructureTest`,
  `ArchitectureTest`, `DddRulesTest` green.
- No commit (you commit `JMOL-0003 Architecture stereotypes` after the lab).
