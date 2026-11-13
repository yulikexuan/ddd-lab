# Week J2 · DDD rules — Spec

* Build a minimal `agilepm` slice (`Product`, `BacklogItem`, `Task`) in J1's `preferred` form, and make it pass the four `JMoleculesDddRules`.
* For each rule, write one fixture that the rule flags.
* Then find out who enforces each rule (jmolecules-apt, ArchUnit, Modulith), and when.

| Part                                                | Status                                                    |
|-----------------------------------------------------|-----------------------------------------------------------|
| Model stubs                                         | TODO J2: no stereotypes, no fields                        |
| `IdentifiersTest`, `ProductTest`, `BacklogItemTest` | red                                                       |
| `agilepm.domain.model.StereotypesTest`              | red; 4 green from the start (see §3)                      |
| `guru.ddd.JMoleculesDddRulesTest`                   | red; `Valid_Slice_Passes_Every_Rule` green from the start |

Base packages: `guru.ddd.agilepm.domain.model.product` (`Product`, `ProductId`) and `….product.backlogitem` (`BacklogItem`, `BacklogItemId`, `Task`, `TaskId`).
Suggested order: §1–§3 (`IdentifiersTest` → `ProductTest` → `BacklogItemTest` → `StereotypesTest`), then §4 fixtures (break each rule the model now follows), then §5 (E7 needs the finished model).

---

## 1. API

| Type                                             | API                                                                                                                                                                                         |
|--------------------------------------------------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `ProductId`, `BacklogItemId`, `TaskId` (records) | `(String id)`, `static of(UUID)`; implement `guru.ddd.common.domain.model.IdentitySpec`                                                                                                     |
| `Product` (final class)                          | `Product(ProductId, String name)`, `getId()`, `name()`                                                                                                                                      |
| `BacklogItem` (final class)                      | `BacklogItem(BacklogItemId, ProductId, String summary)`, `getId()`, `productId()`, `summary()`, `allTasks()`, `defineTask(TaskId, String name)` → `Task`, `renameTask(TaskId, String name)` |
| `Task` (final class)                             | package-private `Task(TaskId, String name)`, `getId()`, `name()`                                                                                                                            |

`Task` has no public constructor: only `BacklogItem` creates and changes tasks.

---

## 2. Invariants

**Ids:** the same rules as J1's `TenantId`:
- they match `IdentitySpec.UUID_FORMAT`, otherwise `IllegalArgumentException`;
- `null` → `NullPointerException`; equality is by value.

**Product**
- Name: not blank, trimmed, ≤ 100 characters after trimming.
- Messages: `The product name is required.` · `The product name must be 100 characters or less.`
- `null` id or name → `NullPointerException`. Equality and hash code by identity only.

**BacklogItem**
- Summary: not blank, trimmed, ≤ 100 characters after trimming.
- Messages: `The summary is required.` · `The summary must be 100 characters or less.`
- `null` id, product id or summary → `NullPointerException`. Equality and hash code by identity only.

**Tasks** (always through the `BacklogItem`)
- `defineTask` creates the task, appends it (definition order) and returns it.
- An id that is already defined → `IllegalArgumentException("The task already exists.")`; the tasks stay unchanged.
- `renameTask` with an unknown id → `IllegalArgumentException("The task does not exist.")`.
- Task name, on define and on rename: not blank, trimmed, ≤ 100. Messages: `The task name is required.` · `The task name must be 100 characters or less.`
- `null` task id or name → `NullPointerException`.
- `allTasks()` cannot be modified (`UnsupportedOperationException`).
- Task equality by identity only; it survives a rename.

---

## 3. Stereotypes (real model, `StereotypesTest`)

| Type                           | Required                                                                                             |
|--------------------------------|------------------------------------------------------------------------------------------------------|
| `Product`                      | `implements AggregateRoot<Product, ProductId>`, `@Identity` field                                    |
| `BacklogItem`                  | `implements AggregateRoot<BacklogItem, BacklogItemId>`, `@Identity` field; refers to `Product` by id |
| `Task`                         | `implements Entity<BacklogItem, TaskId>`, `@Identity` field                                          |
| Ids                            | `implements IdentitySpec, Identifier, ValueObject`                                                   |
| Forbidden                      | any `org.jmolecules.ddd.annotation` type except `@Identity`                                          |
| Modulith `getAggregateRoots()` | exactly `Product`, `BacklogItem`                                                                     |
| Modulith `getValueTypes()`     | exactly the three ids (`Task` is in neither list)                                                    |

Rule 1–4 below are the `JMoleculesDddRules`, numbered in the §4 table.

**Must pass:**
- rule 1 and rule 4 with `allowEmptyShould(false)`, so each must actually check something;
- rule 2 and `all()`;
- the four `guru.ddd.DddRules`, with `GET_ID_MUST_READ_THE_IDENTITY_FIELD` set to `allowEmptyShould(false)`.

**Rule 3 must select nothing:** a typed model has no `@AggregateRoot` / `@Entity` annotations.

**Green from the start:**
- `Identity_Is_The_Only_Ddd_Annotation`;
- rule 2 and `all()`, which allow an empty selection;
- `Rule_3_Has_Nothing_To_Check_In_A_Typed_Model`.

---

## 4. The four rules and your fixtures (`guru.ddd.JMoleculesDddRulesTest`)

A fixture here is a class that breaks one rule on purpose.
Each of the four JMoleculesDddRules gets one, so the test can show that the rule really catches its violation.

Verified against jmolecules-archunit 0.33.0 (`JMoleculesDddRules`), jmolecules-apt 0.33.0 (`JMoleculesProcessor`) and spring-modulith-core 2.1.2.

An *identifiable* is an entity or aggregate root: a class that implements `Identifiable` (every `Entity` and `AggregateRoot` does) or is annotated `@Entity` / `@AggregateRoot`.

| # | Rule                                                   | Selects                                                                                                                                                                                                            | Violation                                                                                     | jmolecules-apt (compile)                                                                                |
|---|--------------------------------------------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|-----------------------------------------------------------------------------------------------|---------------------------------------------------------------------------------------------------------|
| 1 | `entitiesShouldBeDeclaredForUseInSameAggregate`        | fields declared in an identifiable that hold a typed `Entity` that is not an `AggregateRoot`: directly, as a `Collection` element or as a `Map` value                                                              | the entity's `Entity<A, ?>` names another aggregate than the owner's                          | no check                                                                                                |
| 2 | `aggregateReferencesShouldBeViaIdOrAssociation`        | fields declared in an identifiable that hold an aggregate root: a typed `AggregateRoot` (directly, as a `Collection` element or as a `Map` value), or an `@AggregateRoot` class (directly or as any type argument) | every selected field                                                                          | direct field only: `Invalid aggregate root reference! Use identifier reference or Association instead!` |
| 3 | `annotatedEntitiesAndAggregatesNeedToHaveAnIdentifier` | classes annotated **directly** with `@AggregateRoot` / `@Entity`                                                                                                                                                   | no field or method (meta-)annotated `@Identity`, inherited ones included                      | `<Type> needs identity declaration on either field or method!`                                          |
| 4 | `valueObjectsMustNotReferToIdentifiables`              | fields of `ValueObject` / `@ValueObject` / `Identifier` types                                                                                                                                                      | the field's type, ignoring type arguments, is an identifiable (so `List<Product>` passes, E5) | `Value object or identifier must not refer to identifiables!`                                           |

Rules 1, 2 and 4 skip static and synthetic fields. All four come from jMolecules with `allowEmptyShould(true)`: 
- an empty selection passes. 
- A test can override this on its own copy (`rule.allowEmptyShould(false)`, as in §3). 
- `all()` combines the four rules with their defaults.

**Where the rules run:**
- `ApplicationModules.verify()` uses `VerificationOptions.defaults()`, which adds `JMoleculesDddRules.all()`.
  - It also adds `ensureHexagonal(VerificationDepth.LENIENT)`, because the hexagonal artifact is on the classpath (J3).
- Modulith imports production classes only (`DoNotIncludeTests`), so test fixtures never reach `ModuleStructureTest`.

**`ArchRule.check` vs `ArchRule.evaluate`:**
- `check` runs `evaluate` and throws an `AssertionError` that carries the report.
- `evaluate` returns an `EvaluationResult`: `hasViolation()`, `getFailureReport().getDetails()`.
- Both throw when the rule's selection (the `that(…)` / `and(…)` predicates that come before `should`) matches nothing, unless `allowEmptyShould(true)` is set.

### 4.1 Source fixtures

jmolecules-apt is set up at plugin level in `maven-compiler-plugin`, so it also runs on `testCompile`, and it reports what it finds as compile **errors**.
A test fixture that apt catches makes `mvn test-compile` fail, so no test runs at all.
A fixture written in Java must therefore use a violation that apt doesn't check:
- `ProductHoldingTasks` (rule 1): add a field holding the nested `Task`s. `Task` is declared for `BacklogItem`.
- `BacklogItemHoldingProducts` (rule 2): add a **collection** of the nested `Product`. A direct `Product` field doesn't compile (E1).

### 4.2 Generated fixtures (ByteBuddy)

apt rejects every source form of rules 3 and 4 (E2, E3), so these two fixtures are built as bytecode that never went through apt.
- `annotatedAggregateWithoutIdentity()` (rule 3): annotate the type `@AggregateRoot` and give it a plain field.
- `valueObjectReferringToProduct()` (rule 4): annotate the type `@ValueObject` and give it a field of the nested `Product`.

**Hints:**
- API: `.annotateType(AnnotationDescription.Builder.ofType(X.class).build())` and `.defineField(name, type, Visibility.PRIVATE)`.
- Keep the generated names in `guru.ddd`. The nested `Product` is package-private, and ByteBuddy rejects a field type the generated class can't see (`Invisible field type …`).
- The harness saves the class to a `@TempDir` and imports it with `importPath`. The class is never loaded (E8).
  - ArchUnit reads `.class` files, from `file:` or `jar:` locations only. `importClasses(Class)` looks the class up as a classpath resource, and a class ByteBuddy loads into memory has none, so loading it wouldn't help.

---

## 5. Experiments (break, compile/run, observe, revert)

| #  | Where                        | Change                                                                       | Expected                                                                                                                                                                                                                                | Caught by                             |
|----|------------------------------|------------------------------------------------------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|---------------------------------------|
| E1 | `BacklogItemHoldingProducts` | a direct `Product` field instead of a collection                             | test-compile error: `Invalid aggregate root reference! …`                                                                                                                                                                               | jmolecules-apt                        |
| E2 | `JMoleculesDddRulesTest`     | add a new nested class, written in Java (not the ByteBuddy builder): `@AggregateRoot`, one plain field, no `@Identity` | test-compile error: `… needs identity declaration on either field or method!`                                                                                                                                                           | jmolecules-apt                        |
| E3 | `JMoleculesDddRulesTest`     | nested `record …(Product product) implements ValueObject`                    | test-compile error: `Value object or identifier must not refer to identifiables!`                                                                                                                                                       | jmolecules-apt                        |
| E4 | `JMoleculesDddRulesTest`     | `Optional<Product>` field in a typed aggregate                               | compiles; rule 2 reports nothing                                                                                                                                                                                                        | nobody (gap)                          |
| E5 | `JMoleculesDddRulesTest`     | `List<Product>` component in a record that `implements ValueObject`          | compiles; rule 4 reports nothing                                                                                                                                                                                                        | nobody (gap)                          |
| E6 | `JMoleculesDddRulesTest`     | a task class annotated `@Entity` (not typed), with an `@Identity` field so apt accepts it (E2). In the domain it belongs to `BacklogItem`. An annotated `@AggregateRoot` `Product`-like aggregate (e.g. `ProductE6`, with `@Identity`) holds it in a `List` field | compiles; rule 1 reports nothing. Rule 1 selects only typed `Entity` fields, and `@Entity` can't name its aggregate, so the misplaced task goes unnoticed (open upstream: jmolecules#65). The typed `Task` in the same place is flagged (`ProductHoldingTasks`) | nobody (gap)                          |
| E7 | `Product` (main)             | add a `List<Task>` field                                                     | `ModuleStructureTest` fails: `Field g.d.a.d.m.p.Product.tasks is of type List and declared to be used from aggregate BacklogItem!`; `detectViolations(VerificationOptions.defaults().withoutAdditionalVerifications())` reports nothing | Modulith (`JMoleculesDddRules.all()`) |
| E8 | `Generated_Fixtures`         | evaluate `all()` on the rule-3 fixture                                       | `ClassNotFoundException`: rules 1 and 2 `reflect()` the fields of identifiables, and the generated class was never loaded                                                                                                               | ArchUnit                              |

E7 needs the model done. `StereotypesTest`'s rule 1 also fails.
E4–E6 compile and break no rule, so their fixtures stay in `JMoleculesDddRulesTest` as documented gaps; revert the others.

### 5.1 Closing E4–E6 (`guru.ddd.DddRules`)

jMolecules still misses E4–E6; `ArchitectureTest` now catches them at test time.

| Rule                                               | Gap | No …                                                                                                  |
|----------------------------------------------------|-----|-------------------------------------------------------------------------------------------------------|
| `ENTITIES_MUST_NOT_HOLD_AGGREGATES`                | E4  | field of an entity/aggregate refers to an aggregate root, however wrapped                             |
| `VALUE_TYPES_MUST_NOT_HOLD_ENTITIES_OR_AGGREGATES` | E5  | field of a value type refers to an entity/aggregate, however wrapped                                  |
| `ENTITIES_MUST_BE_TYPED`                           | E6  | class annotated directly with `@Entity` without `implements Entity<A, ID>`                             |
| `AGGREGATE_ROOTS_MUST_BE_TYPED`                    | –   | class annotated directly with `@AggregateRoot` without `implements AggregateRoot<A, ID>` (J1's `annotated`, `hybrid` excluded) |

- "However wrapped": every type argument, wildcard bound and array component, at any depth. `Association`'s type
  arguments are skipped: it is a reference by id.
- Fixtures: `DddRulesTest`.

## 6. Run

```bash
# J2 lab
JAVA_HOME="C:/dev/java/jdk-25" mvn test -Dtest='JMoleculesDddRulesTest,guru/ddd/agilepm/**'
# structure + architecture
JAVA_HOME="C:/dev/java/jdk-25" mvn test -Dtest='ModuleStructureTest,ArchitectureTest'
# everything
JAVA_HOME="C:/dev/java/jdk-25" mvn verify
```

## 7. Done when

- `IdentifiersTest`, `ProductTest`, `BacklogItemTest`, `agilepm.domain.model.StereotypesTest` and `JMoleculesDddRulesTest` are green.
- E1–E8 have been run; all are reverted except the E4–E6 and E8 fixtures.
- `mvn verify` is green, including `ModuleStructureTest` and `ArchitectureTest`.
- The note is written at `docs/iddd/jmolecules/labs/J2-ddd-rules.md` ([template](../README.md#4-lab-note-template)).
- The review is addressed; commit `JMOL-0002 DDD rules`.

## 8. Note prompts

1. For each rule, who enforces it first (apt at compile time, ArchUnit at test time, or Modulith `verify()`)? Which rule is ArchUnit-only, and what does ArchUnit add to rule 2?
2. Rule 1 needs the type model. Why can't `@Entity` express it, and does that shift J1's trade-off between annotations and types?
3. Rules 3 and 4 can't be violated in source that passes apt. Are they still worth running? When does bytecode skip the processor?
4. Gaps E4–E6: would you close any of them with a `guru.ddd.DddRules` rule, as in J1? Which one, and is it worth it?
5. `check` vs `evaluate`: which belongs in a guard test, which in a fixture test, and why?
6. Should `BacklogItem` refer to `Product` by `ProductId` or by `Association<Product, ProductId>`? What changes for the rules, Modulith and persistence (J5, IDDD Week 10)?

