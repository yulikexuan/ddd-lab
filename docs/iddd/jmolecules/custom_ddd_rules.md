# Custom DDD rules (`guru.ddd.DddRules`)

ArchUnit rules that close gaps jMolecules leaves open (jmolecules-apt and `JMoleculesDddRules`, integrations 0.33.0).

- Code: [`DddRules`](../../../src/test/java/guru/ddd/DddRules.java)
- Fixtures: [`DddRulesTest`](../../../src/test/java/guru/ddd/DddRulesTest.java)
- Lab notes: [J1](labs/J1-stereotypes-as-code.md) · [J2](labs/J2-ddd-rules.md) · [J2 spec §5.1](labs/J2-spec.md)

---

## 1. Predicates

| Name                     | Matches                                                                                 |
|--------------------------|-----------------------------------------------------------------------------------------|
| `VALUE_TYPES`            | meta-`@ValueObject` ∨ `types.ValueObject` ∨ `Identifier`                                |
| `ENTITIES_OR_AGGREGATES` | `types.Entity` (incl. `AggregateRoot`) ∨ meta-`@Entity` (incl. `@AggregateRoot`)        |
| `AGGREGATES`             | `types.AggregateRoot` ∨ meta-`@AggregateRoot`                                           |

`Identifier` counts as a value type in every rule.

---

## 2. Rules

| # | Rule                                               | Applies to                                        | Forbids                                                                       | Empty selection | Added          |
|---|----------------------------------------------------|---------------------------------------------------|-------------------------------------------------------------------------------|-----------------|----------------|
| 1 | `VALUE_TYPES_MUST_NOT_BE_IDENTIFIABLE`             | value types                                       | being assignable to `Identifiable` (`Entity`, `AggregateRoot`, `Association`) | fails           | J1             |
| 2 | `VALUE_TYPES_MUST_NOT_BE_ENTITIES_OR_AGGREGATES`   | value types                                       | being meta-annotated `@Entity` (incl. `@AggregateRoot`)                       | fails           | J1             |
| 3 | `VALUE_TYPES_MUST_NOT_DECLARE_IDENTITY`            | members of value types                            | a field or method meta-annotated `@Identity`                                  | fails           | J1 (E5)        |
| 4 | `GET_ID_MUST_READ_THE_IDENTITY_FIELD`              | `Identifiable` classes with an `@Identity` field  | a `getId()` that doesn't read every `@Identity` field                         | passes          | J1 `preferred` |
| 5 | `ENTITIES_MUST_NOT_HOLD_AGGREGATES`                | fields of entities / aggregates                   | referring to an aggregate root, however wrapped                               | fails           | J2 (E4)        |
| 6 | `VALUE_TYPES_MUST_NOT_HOLD_ENTITIES_OR_AGGREGATES` | fields of value types                             | referring to an entity / aggregate, however wrapped                           | fails           | J2 (E5)        |
| 7 | `ENTITIES_MUST_BE_TYPED`                           | classes annotated `@Entity`                       | not implementing `types.Entity<A, ID>`                                        | passes          | J2 (E6)        |
| 8 | `AGGREGATE_ROOTS_MUST_BE_TYPED`                    | classes annotated `@AggregateRoot` (J1 carve-out) | not implementing `types.AggregateRoot<A, ID>`                                 | passes          | J2             |

"Empty selection: passes" = `allowEmptyShould(true)`. The others use ArchUnit's default (no `archunit.properties`).

### Rules 1–3 · a value has no identity

- jMolecules only checks what a type *refers to*, never what it *is*: `@ValueObject` + `@Identity`, or
  `ValueObject` + `Identifiable`, pass both apt and `JMoleculesDddRules`.

### Rule 4 · `getId()` and `@Identity` don't drift

- Only matters when a class declares both (J1 `preferred`, `agilepm`).
- Checks the class's own no-arg `getId()` only: an inherited one can't read a subclass's private field.
- `@Identity` on a method is out of scope.

### Rules 5–6 · "however wrapped"

- Walks the field's generic type: raw type, every type argument, wildcard bound and array component, at any depth.
  Type variables → erasure.
- Stops at `Association`: keeps `Association` itself, skips its type arguments (a reference by id).
- Flagged (fixtures): `Optional<Agg>` (E4), `Map<Agg, String>` key, `Map<String, List<Agg>>`, value `List<Agg>` (E5),
  `@ValueObject` with `Optional<TypedEntity>`, `Identifier` with `Set<@AggregateRoot …>`.
- Allowed (fixtures): `List<TypedEntity>` / `Map<String, TypedEntity>` in an aggregate, `Optional<TypedId>`,
  `List<Association<…>>`.
- One violation per distinct target per field.

### Rules 7–8 · stereotypes must be typed

- Only `Entity<A, ID>` names its aggregate. jMolecules rule 1 never selects a bare `@Entity` (E6,
  [jmolecules#65](https://github.com/xmolecules/jmolecules/issues/65)).
- Typed roots get javac checks on `getId()` and generic bounds. `Entity<T extends AggregateRoot<T, ?>, ID>` already
  forces a typed root for any typed entity.
- Hybrid (annotation + interface) passes.
- Select direct annotations only (`areAnnotatedWith`), unlike the meta-annotation predicates in §1.
- Rule 8 excludes J1's `identity.annotated..` and `identity.hybrid..` (annotation-only by design). Delete the
  exclusion when those packages go.

---

## 3. vs jMolecules

| Concern                                  | jmolecules-apt (compile) | `JMoleculesDddRules` (test)                                                   | `DddRules`                                      |
|------------------------------------------|--------------------------|-------------------------------------------------------------------------------|-------------------------------------------------|
| value type is / acts as an identifiable  | –                        | –                                                                             | 1, 2, 3                                         |
| `getId()` drifts from `@Identity`        | –                        | –                                                                             | 4                                               |
| entity / aggregate holds an aggregate    | direct field (E1)        | rule 2: + `Collection` elements, `Map` values; annotated target: all type args | 5: any wrapper, any depth (closes E4)           |
| value type holds an entity / aggregate   | direct field (E3)        | rule 4: field type only                                                       | 6: any wrapper, any depth (closes E5)           |
| entity used only in its own aggregate    | –                        | rule 1: typed `Entity` only                                                   | 7 forces typing, so rule 1 sees it (closes E6) |
| annotated entity / aggregate has an id   | yes (E2)                 | rule 3                                                                        | – (8 bans annotation-only roots outside J1)     |

- Overlap on direct fields (5, 6 vs apt) is harmless. It can't be tested from source: apt rejects it first.
- E4–E6 fixtures stay in `JMoleculesDddRulesTest` to document the jMolecules gaps.

---

## 4. Where they run

| Runner                                               | Rules                                    | Classes                                    |
|------------------------------------------------------|------------------------------------------|--------------------------------------------|
| `ArchitectureTest` (`ArchTests.in(DddRules.class)`)  | 1–8                                      | production `guru.ddd`, tests excluded      |
| `StereotypesTest`: J1 `annotated`, `typed`, `hybrid` | 1–3                                      | its package                                |
| `StereotypesTest`: J1 `preferred`, `agilepm`         | 1–4 (4 with `allowEmptyShould(false)`)   | its package                                |
| `DddRulesTest`                                       | 1–8                                      | nested accept / reject fixtures            |
| Modulith `ApplicationModules.verify()`               | none (runs `JMoleculesDddRules.all()`)   | –                                          |

```bash
JAVA_HOME="C:/dev/java/jdk-25" mvn test -Dtest='DddRulesTest,ArchitectureTest'
```
