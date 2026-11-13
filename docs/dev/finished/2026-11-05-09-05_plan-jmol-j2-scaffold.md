# Plan — scaffold jMolecules Week J2 (DDD rules — `agilepm`)

Decisions: full scaffold · empty fixture shells (you fill them) · ByteBuddy fixtures for rules 3/4 · minimal slice, no tenant · model in J1 `preferred` form · branch `week-j02` off `week-j01`.

## Verified facts (probe run 2026-11-05, removed; jmolecules-apt/archunit 0.33.0, spring-modulith-core 2.1.2)

- jmolecules-apt runs on **test-compile** too and rejects source fixtures for rule 2 (direct aggregate field), rule 3 (no `@Identity`), rule 4 (VO field of an identifiable).
- Compiles, ArchUnit flags: rule 1 (`List<Task>` in a foreign aggregate; apt has no rule 1), rule 2 with `List<Product>` (apt checks direct field types only).
- Gaps (no one flags): rule 2 `Optional<Product>`; rule 4 `List<Product>` in a VO.
- Rule 3 on a typed-only model selects nothing; with `allowEmptyShould(false)` even `evaluate` throws `AssertionError`.
- ByteBuddy (`saveIn` + `ClassFileImporter.importPath`) works for rules 3/4. Generated class must sit in the fixtures' package (visibility). `all()` on generated classes → `ClassNotFoundException` (rules 1/2 call `reflect()`).
- `ApplicationModules` imports `DoNotIncludeTests`; `VerificationOptions.defaults()` adds `JMoleculesDddRules.all()` (+ `ensureHexagonal(LENIENT)` — J3).

## Layout

```
main  guru.ddd.agilepm.domain.model.product              Product, ProductId
      guru.ddd.agilepm.domain.model.product.backlogitem  BacklogItem, BacklogItemId, Task, TaskId
test  guru.ddd.agilepm.domain.model                      IdentifiersTest, StereotypesTest
      ...product                                         ProductTest
      ...product.backlogitem                             BacklogItemTest
      guru.ddd                                           JMoleculesDddRulesTest (self-contained fixtures, next to DddRulesTest)
docs  docs/iddd/jmolecules/labs/J2-spec.md
```

## Stubs (no stereotypes, no fields; bodies throw `UnsupportedOperationException("TODO J2")`)

| Type                          | API                                                                                                                  |
|-------------------------------|----------------------------------------------------------------------------------------------------------------------|
| `ProductId`, `BacklogItemId`, `TaskId` (records) | `(String id)`, `static of(UUID)`; implement `IdentitySpec`                                         |
| `Product`                     | `Product(ProductId, String name)`, `getId()`, `name()`                                                               |
| `BacklogItem`                 | `BacklogItem(BacklogItemId, ProductId, String summary)`, `getId()`, `productId()`, `summary()`, `tasks()`, `defineTask(TaskId, String)`, `renameTask(TaskId, String)` |
| `Task`                        | package-private `Task(TaskId, String name)`, `getId()`, `name()`                                                     |

## Failing tests

- Ids: `of` keeps value, value equality, null → NPE, non-UUID → IAE.
- `Product` / `BacklogItem`: holds state, trims, blank / >100 → IAE (messages in spec), null → NPE, equality by id.
- Tasks: `defineTask` adds + returns; duplicate id → IAE; `renameTask`; unknown id → IAE; `tasks()` unmodifiable; task name rules.
- `StereotypesTest` (real model): `AggregateRoot<Product, ProductId>`, `AggregateRoot<BacklogItem, BacklogItemId>`, `Entity<BacklogItem, TaskId>`; `@Identity` fields; ids `Identifier` + `ValueObject`; only `@Identity` annotation; rules 1, 2, 4 + `all()` + project `DddRules` pass (rules 1, 4, `GET_ID` with `allowEmptyShould(false)`); rule 3 has nothing to check; Modulith lists Product/BacklogItem as roots, ids as value types, Task in neither.
- `JMoleculesDddRulesTest`: valid nested `Product`/`BacklogItem`/`Task`/ids given; empty shells `ProductHoldingTasks` (rule 1), `BacklogItemHoldingProducts` (rule 2), ByteBuddy builders `annotatedAggregateWithoutIdentity()` (rule 3), `valueObjectReferringToProduct()` (rule 4). Tests: each rule flags its fixture (details name it); `all()` flags both source fixtures; `check` throws where `evaluate` reports.

## Spec (`J2-spec.md`, J1 format)

Goal, status table, API, rules/messages, the four rules (what each selects, apt overlap), fixtures, experiments E1–E8 (apt-blocked E1–E3, gaps E4–E6, Modulith runs rules E7, `all()` on bytecode E8), run commands, done when, note prompts (apt vs ArchUnit; rule 1 needs types; rule 3 vacuous; close a gap?; check vs evaluate; `ProductId` vs `Association`).

## Verify

- `mvn test-compile` green.
- `mvn test`: only new J2 tests red, for the right reason (TODO / assertion); `ModuleStructureTest`, `ArchitectureTest`, J1 tests green.
- Probe E6 (annotated `@Entity` silent for rule 1) and E7 (Modulith fails on main rule-1 violation, passes `withoutAdditionalVerifications()`) before writing them as facts; revert probes.
- No commit (you commit `JMOL-0002 DDD rules` after the lab).
