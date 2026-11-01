# Plan · Value types must not have identity (ArchUnit)

jmolecules-apt 0.33.0 and `JMoleculesDddRules` only check what a type *references*. Neither rejects a value object or
identifier that *is* identifiable (verified: `@ValueObject` + `@Identity`, `ValueObject` + `Identifiable` both pass).

## Value type

`metaAnnotatedWith(@ValueObject)` ∨ `assignableTo(types.ValueObject)` ∨ `assignableTo(Identifier)`

## Rules — `DomainRules` (already run by `ArchitectureTest`)

| Rule                                             | No value type may …                                               |
|--------------------------------------------------|-------------------------------------------------------------------|
| `VALUE_TYPES_MUST_NOT_BE_IDENTIFIABLE`           | be assignable to `Identifiable` (covers `Entity`, `AggregateRoot`) |
| `VALUE_TYPES_MUST_NOT_BE_ENTITIES_OR_AGGREGATES` | be meta-annotated `@Entity` / `@AggregateRoot`                    |
| `VALUE_TYPES_MUST_NOT_DECLARE_IDENTITY`          | declare a field or method meta-annotated `@Identity`              |

## Rule test — `src/test/java/guru/ddd/DomainRulesTest`

- Nested fixture types, imported with `ClassFileImporter().importClasses(..)`.
- Each rule: violating fixtures → violation; valid fixtures (annotated VO, typed VO, `Identifier`, VO holding an
  `Identifier`) → none.
- Fixtures are test classes: excluded from `ArchitectureTest` and Modulith. They must still pass jmolecules-apt
  (e.g. a `@ValueObject @Entity` fixture needs an `@Identity`).

## Spec

`J1-spec.md` §4: add E5: make `FullName` identifiable → `ArchitectureTest` fails (custom ArchUnit).

## Verify

- `mvn verify` green.
- E5 by hand: temporary identifiable value type in `typed` → `ArchitectureTest` red → revert.
