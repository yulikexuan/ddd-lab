# Week J2 · DDD rules

Spec: [J2-spec.md](J2-spec.md) · Code: `guru.ddd.agilepm.domain.model.product{,.backlogitem}` ·
Fixtures: `guru.ddd.JMoleculesDddRulesTest`

---

## In my own words

> ½ page: what each of the four `JMoleculesDddRules` claims, and why it matters.

**Rule 1** `JMoleculesDddRules::entitiesShouldBeDeclaredForUseInSameAggregate`
- An entity should be referred from one and only one Aggregate
- It checks that the entity is held only by 
  - the aggregate it names in Entity<A, ?> 
  - or by another entity of that same aggregate.
``` 
  BacklogItem (aggregate root)
   └─ Task implements Entity<BacklogItem, TaskId>
       └─ EstimationLogEntry implements Entity<BacklogItem, …>   ← held by Task, not by BacklogItem
```

**Rule 2** `JMoleculesDddRules::aggregateReferencesShouldBeViaIdOrAssociation`
- An entity or aggregate must not hold another aggregate root as a field (directly, as a Collection element or as a Map value). 
  - Refer to it by its ID or by an Association."

**Rule 3** `JMoleculesDddRules::annotatedEntitiesAndAggregatesNeedToHaveAnIdentifier`
- Classes annotated with jMolecules ``@AggregateRoot` or `@Entity` must declare or inherit a field or method annotated with `@Identity`.

**Rule 4** `JMoleculesDddRules::valueObjectsMustNotReferToIdentifiables`
- Value objects and ID types must not have a field whose type is an entity or an aggregate (field type only, so collections slip through; see E5).

### Mnemonic: an aggregate is a tree

```
Product (root)          BacklogItem (root)
                         ├─ productId ─────────► Product   (ID only, across trees)
                         └─ Task (branch)
                             └─ EstimationLogEntry (branch)
                                 └─ values (leaves) 
```

| Tree   | DDD                              |
|--------|----------------------------------|
| tree   | aggregate (consistency boundary) |
| root   | aggregate root                   |
| branch | entity inside the aggregate      |
| leaf   | value object or identifier       |

- Root and branches have IDs → rule 3 → by jmolecules-apt compile 
- Leaves never point at a root or branch → rule 4 → by jmolecules-apt compile 
- A branch stays on its own tree → rule 1 → ArchUnit Test 
- Trees link to each other only by ID → rule 2 → by jmolecules-apt compile but only for direct field only 

---

## What jMolecules checks or generates here

> Rule / converter / generated code, and the proof (test, `javap`).

### Who enforces each rule (prompt 1)

> For each rule, who enforces it first (apt at compile time, ArchUnit at test time, or Modulith `verify()`)?
> Which rule is ArchUnit-only, and what does ArchUnit add to rule 2?

| # | Rule                                                   | jmolecules-apt (compile) | ArchUnit (test)                                                         | Modulith `verify()` (test) |
|---|--------------------------------------------------------|--------------------------|-------------------------------------------------------------------------|----------------------------|
| 1 | `entitiesShouldBeDeclaredForUseInSameAggregate`        | no check                 | yes (E7)                                                                | yes (E7)                   |
| 2 | `aggregateReferencesShouldBeViaIdOrAssociation`        | direct field only (E1)   | + `Collection` elements, `Map` values; annotated target: all type args  | yes                        |
| 3 | `annotatedEntitiesAndAggregatesNeedToHaveAnIdentifier` | yes (E2)                 | only bytecode that skipped apt                                          | yes                        |
| 4 | `valueObjectsMustNotReferToIdentifiables`              | yes (E3)                 | only bytecode that skipped apt                                          | yes                        |

- Modulith runs `JMoleculesDddRules.all()` through `VerificationOptions.defaults()`, on production classes only.

What ArchUnit adds to rule 2 (scratchpad probe, not kept in the repo):

```java
@org.jmolecules.ddd.annotation.AggregateRoot
class AnnotatedProduct { @Identity Pid id; }
class TypedProduct implements AggregateRoot<TypedProduct, Pid> { … }

class Holder implements AggregateRoot<Holder, Hid> {
    Optional<AnnotatedProduct> annotatedOptional;  // flagged
    Map<AnnotatedProduct, String> annotatedMapKey; // flagged (key)
    Optional<TypedProduct> typedOptional;          // not flagged (= E4)
    Map<TypedProduct, String> typedMapKey;         // not flagged
    List<TypedProduct> typedList;                  // flagged
}
```

- Typed target (`IsAssignableTypeField`): unwraps `Collection` elements and `Map` values only.
- Annotated `@AggregateRoot` target (`ParameterizedFieldOfTypeAnnotatedWith`): checks every type argument of the field's generic type.
- So E4 is a typed-only gap: the same `Optional` field to an annotated aggregate is flagged.

Answers: 
1. Who enforces each rule first? jMolecules-APT can catch Rule 2, 3, 4 first when compiling or building, ArchUnit Test can catch Rule 1 first 
2. Which rule is ArchUnit-only?: Rule 1, because apt doesn't check it. Modulith verify() only runs the same ArchUnit rule, so it isn't a separate check.
3. What does ArchUnit add to Rule 2? 
   - jmolecules-apt can only catch direct field reference of aggregate root, 
   - but ArchUnit Test can also catch aggregate root references in a Collection, in values of a Map, or type args

---

### Experiments

| #  | Change                                                            | Result                                                                                                                                                               | Caught by          | When    |
|----|-------------------------------------------------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------|--------------------|---------|
| E1 | direct `Product` field in `BacklogItemHoldingProducts`            | `Invalid aggregate root reference! …`                                                                                                                                | jmolecules-apt     | compile |
| E2 | Java `@AggregateRoot` class, plain field, no `@Identity`          | `… needs identity declaration on either field or method!`                                                                                                            | jmolecules-apt     | compile |
| E3 | `record ProductE3(Product product) implements ValueObject`        | `Value object or identifier must not refer to identifiables!`; no test runs at all                                                                                   | jmolecules-apt     | compile |
| E4 | `Optional<Product>` in `ProductE4`                                | compiles; rule 2 reports nothing                                                                                                                                     | nobody (gap)       | –       |
| E5 | `record Data(List<Product> products) implements ValueObject`      | compiles; rule 4 reports nothing                                                                                                                                     | nobody (gap)       | –       |
| E6 | `@Entity AnnotatedTask` in a `List` of `@AggregateRoot ProductE6` | compiles; rule 1 selects nothing (`allowEmptyShould(false)` → `failed to check any classes`)                                                                         | nobody (gap)       | –       |
| E7 | `List<Task>` in main `Product`                                    | `ModuleStructureTest` and `StereotypesTest` (rule 1, `all()`): `Field g.d.a.d.m.p.Product.tasks is of type List and declared to be used from aggregate BacklogItem!` | Modulith, ArchUnit | test    |
| E8 | `all()` on the generated rule-3 fixture                           | `ArchUnitException$ReflectionException`, root cause `ClassNotFoundException: guru.ddd.GeneratedAggregateWithoutIdentity`                                             | ArchUnit           | test    |

Why E8 throws:

- Rule 1 runs first in `all()`. Its selection (`IsAssignableTypeField`) calls `JavaField.reflect()`, which loads the owner class with `Class.forName`.
- The generated class only exists as a `.class` file in a `@TempDir` (`importPath`), so the JVM can't load it.
- The exception stops the whole composite, so rules 2–4 never run. Rule 3 alone works: it reads ArchUnit's model only.

---

### Rules 3 and 4 vs APT (prompt 3)

> Rules 3 and 4 can't be violated in source that passes apt. Are they still worth running?
> When does bytecode skip the processor?

- apt reports violations as compile errors, so violating source never reaches a test (E2, E3).
- Seen in this lab: bytecode generated by ByteBuddy (§4.2) never went through apt.

When bytecode skips apt:

- Generated bytecode: ByteBuddy, ASM, anything built at runtime or after `javac`.
- Processor not configured: `pom.xml` lists processors explicitly (`annotationProcessorPaths`), which turns off
  javac's auto-discovery. Dropping `jmolecules-apt` from that list disables the checks with no error. `javac -proc:none`
  does the same (the rule-2 probe above was compiled that way).
- IDE builds with annotation processing disabled.
- Other compilers: Kotlin or Groovy sources don't run javac processors unless something like kapt is wired in (not
  checked for jmolecules-apt).
- Classes from jars built elsewhere: a processor only checks the sources in the current compile.

Worth running?

- Here they can't fail on compiled source, since apt rejects violations first (E2, E3).
- They cost nothing extra: Modulith's `verify()` runs `all()` anyway.
- They are the only check for the cases above.
- In this lab, rule 3 has nothing to check on the typed model.
- Verdict: keep them, as a safety net for bytecode that skipped apt.

My Answers: 
1. Yes, ArchUnit tests & Modulith verify() still worth running because bytecode can come from different places and skip jmolecules-apt  
2. Bytecode skips jmolecules-apt when it wasn't produced by a javac compile with the processor on the path: 
   - ByteBuddy-generated classes, other compilers, or jars built elsewhere.

---

### `check` vs `evaluate` (prompt 5)

- `ArchRule::check` 
- `CanBeEvaluated:evaluate`
  - `ArchRule extends CanBeEvaluated, CanOverrideDescription<ArchRule>`

> `check` vs `evaluate`: which belongs in a guard test, which in a fixture test, and why?

- `check` runs `evaluate` and throws an `AssertionError` that carries the report.
- `evaluate` returns an `EvaluationResult`: `hasViolation()`, `getFailureReport().getDetails()`.
- Both throw on an empty selection unless `allowEmptyShould(true)`.

My Answers
- `check` belongs in a guard test, because it can throw an `AssertionError`, however, `evaluate` can throw on an empty selection 
- `evaluate` belongs in a fixture test: the violation is expected, so `check` would throw on success and leave only
  `assertThatThrownBy` plus a message match. `evaluate` returns the result, so the test asserts `hasViolation()` and
  that `getFailureReport().getDetails()` names the fixture, i.e. *which* violation fired.
- In `JMoleculesDddRulesTest`: `Valid_Slice_Passes_Every_Rule` (guard, `check`), `Source_Fixtures` (fixture,
  `evaluate`), `Check_Throws_Where_Evaluate_Only_Reports` (both side by side).


---

## Choices I made

### Rule 1 and the type model (prompt 2)

> Rule 1 needs the type model. Why can't `@Entity` express it, and does that shift J1's trade-off between annotations and types?

- Rule 1 selects only fields whose type (or `Collection` element / `Map` value) is a typed `Entity`, then reads the owning aggregate from `Entity<A, ?>`'s first type argument (jmolecules-archunit 0.33.0).
- `@Entity` has no attribute that names an aggregate, so an annotated entity is never selected (E6).
- The owner's form doesn't matter: a typed `Task` held by an annotated `@AggregateRoot` is still flagged.
- Upstream: [jmolecules#65](https://github.com/xmolecules/jmolecules/issues/65) proposes an optional aggregate attribute on `@Entity`. 
  - Open since 2021-10-01, no comments, no milestone (checked 2026-11-11).

My Answers: 
- Currently, there is no way to use annotation `@Entity` to say which aggregate it belongs to. 
- Does it shift J1's trade-off? Yes, further toward types. 
  - In J1 the forms differed in *when* a violation surfaced (javac vs apt). 
  - Rule 1 differs in *whether* it's checked at all: 
    - typed entities are checked at test time (E7), annotated ones never (E6). 
      - Entities must be typed, and so must their root: `Entity<T extends AggregateRoot<T, ?>, ID>` (javac).
      - Only the *holder* may be annotated (line 190).

---

### Gaps E4–E6 (prompt 4)

> Would you close any of them with a `guru.ddd.DddRules` rule, as in J1? Which one, and is it worth it?

- The E4–E6 fixtures and the E8 test stay in `JMoleculesDddRulesTest` as documented gaps.

My Answer: Yes, I would like to close E4-E6.  

### `ProductId` vs `Association<Product, ProductId>` (prompt 6)

> Should `BacklogItem` refer to `Product` by `ProductId` or by `Association<Product, ProductId>`?
> What changes for the rules, Modulith and persistence (J5, IDDD Week 10)?

- The model currently uses `ProductId` (`BacklogItem.productId`).

My Answer: `ProductId` for now, since I haven't learned `Association` yet.
- What changes for the rules, Modulith and persistence: deferred to J5 / IDDD Week 10.

---

## Open questions

> What is still unclear or disputed.

None for now.
