# Week J1 · Stereotypes as code

Spec: [J1-spec.md](J1-spec.md) · Code:
`guru.ddd.identityaccess.domain.model.identity.{annotated,typed,hybrid,preferred}`

---

## In my own words

> ½ page: what each stereotype claims (`@AggregateRoot`, `@Entity`,
> `@ValueObject`, `@Identity`, `Identifier`) and
> why it matters.

**`@AggregateRoot`:**
- Claims that the annotated class is the root entity of an aggregate: 
  - the aggregate's consistency boundary and its only entry point. 
  - Invariants that span the aggregate are kept through the root.
- `@AggregateRoot` is itself annotated `@Entity`, so an aggregate root *is* an entity, with an identity.
- Other aggregates refer to it only by id or `Association` (`aggregateReferencesShouldBeViaIdOrAssociation`).
- **Type Form:** `AggregateRoot<T extends AggregateRoot<T, ID>, ID extends Identifier>`.

**`@Entity`:**
- Claims that the annotated class has an identity that stays the same while its state changes, and that it is equal to another instance by identity only. 
  - It says nothing about persistence (that is JPA's `@Entity`).
- An entity lives inside an aggregate (`entitiesShouldBeDeclaredForUseInSameAggregate`).
- **Type Form:** `Entity<T extends AggregateRoot<T, ?>, ID>`.
- An annotated entity must declare an `@Identity` (E1).

**`@ValueObject`:**
- Claims that the annotated class is defined by its attributes only: no identity, immutable, equal by value, and replaced rather than changed (`withChanged*` returns a new instance).
- It must not refer to identifiable, i.e. entities or aggregates (E3). 
  - Holding another aggregate's `Identifier` is fine: that is a reference by id.
- **Type Form:** `record ... implements ValueObject`
- jMolecules does not stop a value object from *having* an identity; `DddRules` closes that gap (E5).

**`@Identity`:**
- Claims that the annotated field or method holds the identity of an entity or aggregate root.
- Required on annotated entities and aggregates (E1); forbidden on value types by `DddRules` (E5).
- The type model has no counterpart annotation: `Identifiable.getId()` is the identity declaration.

**`Identifier`:** an empty marker interface in `org.jmolecules.ddd.types`, not an annotation
- Claims that the implementing type is the identity of an entity or aggregate, e.g. `TenantId implements Identifier`.
- It bounds `ID` in `AggregateRoot<T, ID>`, so `AggregateRoot<Tenant, String>` does not compile (E2).
- It does not extend `ValueObject`, so Modulith does not list a typed `TenantId`
  as a value type (E4).

**Why it matters:** a stereotype only *declares* the design; constructors and
`AssertionConcern` keep the invariants.
The declaration makes the design checkable (jmolecules-apt, ArchUnit), visible
to Modulith (`getAggregateRoots()`,
`getValueTypes()`) and usable by integrations (J5).

---

## What jMolecules checks or generates here

> Rule / converter / generated code, and the proof (test, `javap`).

### Who caught what (prompt 3)

| #  | Change                                                   | Package                   | Caught by              | When (compile / test) |
|----|----------------------------------------------------------|---------------------------|------------------------|-----------------------|
| E1 | remove `@Identity` from `Tenant`                         | annotated, hybrid         | jmolecules-apt         | compile               |
| E2 | `AggregateRoot<Tenant, String>` / `<FullName, TenantId>` | typed                     | javac (generic bounds) | compile               |
| E3 | `Tenant` field in `FullName`                             | annotated, typed, hybrid  | jmolecules-apt         | compile               |
| E4 | typed `TenantId implements Identifier, ValueObject`      | typed                     | Modulith               | test                  |
| E5 | `@Identity` on `FullName.firstName`                      | annotated, hybrid         | ArchUnit (`DddRules`)  | test                  |

> Which form gets more checked at compile time?

**`typed` gets more checked at compile time.**
- In typed, removing getId() (typed's version of E1) and E2 are both javac errors, and javac shows them right in the editor.
- Annotated gets its compile-time checks only from jmolecules-apt, which reports them only when you build.
- Typed's blind spot is E4, which only a test catches.

### What is not checked

> What did jMolecules leave unchecked, and how does `DddRules` close the gap?

Not checked by jMolecules:

1. Value types must not be identifiable
2. Value types must not be entities, not be aggregates either
3. Value types must not declare identity fields or methods
4. A typed aggregate's `getId()` must return its `@Identity` field (only matters when both are declared, as in `preferred`)

`DddRules` also counts `Identifier` as a value type (`@ValueObject`, `ValueObject` or `Identifier`); jMolecules does not.
It closes the gaps with four `ArchRule`s:
1. `VALUE_TYPES_MUST_NOT_BE_IDENTIFIABLE`
2. `VALUE_TYPES_MUST_NOT_BE_ENTITIES_OR_AGGREGATES`
3. `VALUE_TYPES_MUST_NOT_DECLARE_IDENTITY`
4. `GET_ID_MUST_READ_THE_IDENTITY_FIELD`

---

## Choices I made

### Annotated `TenantId`: `@ValueObject` vs `implements Identifier` (prompt 1)

> What does `@ValueObject` lose compared with `Identifier` (J5: Spring converters, Jackson)?

**`@ValueObject` loses the jmolecules-spring converters** 
- Those converters only match `Identifier` types, so Spring Data JDBC and Spring MVC get no automatic `String` ↔ `TenantId` conversion (J5).
- Jackson loses nothing: per the jmolecules-jackson readme, it writes a single-property `@ValueObject` as its raw value, like an `Identifier` (to check in J5).
- `@Identity` stays on `Tenant.id`. 
  - On `TenantId` itself, `DddRules` would reject it (E5).

### `getId()` vs `tenantId()` (prompt 2)

> Which reads better, and can you keep both?

**`tenantId()` reads better.** yes, we can keep both. 

### Hybrid `TenantId`: `Identifier` + `@ValueObject` (prompt 4)

> What does each stereotype contribute to the DDD rules, Modulith and J5's integrations? Any conflicts?

- `@ValueObject`: Modulith lists `TenantId` as a value type.
- `Identifier`: the jmolecules-spring converters (J5), and it satisfies the `ID extends Identifier` bound if a typed aggregate uses it.
- Either one makes `TenantId` a value type for `DddRules`.
- No conflict: the hybrid `StereotypesTest` passes all jMolecules and project rules, and Modulith lists `TenantId` as a value type.

### The form I keep for `identityaccess` (prompt 5)

> Which one, and why?

I keep the `preferred` model: the type form, plus `@Identity` on `Tenant.id`, plus `TenantId implements Identifier, ValueObject`.
- Type form: javac catches E2 and a missing `getId()` right in the editor.
- `@Identity`: Spring Data JDBC finds the id without Spring's `@Id` (see §2.1 of [typed_model_with_spring_data_jdbc](../typed_model_with_spring_data_jdbc.md)).
- `ValueObject` on `TenantId`: an id is a value (as in IDDD), and Modulith lists it as one.
- `GET_ID_MUST_READ_THE_IDENTITY_FIELD` keeps `getId()` and `@Identity` in sync.

---

## Open questions

> What is still unclear or disputed.

Nothing disputed. The open persistence questions are in §5 of
[typed_model_with_spring_data_jdbc](../typed_model_with_spring_data_jdbc.md), to settle in J5 / IDDD Week 12.
