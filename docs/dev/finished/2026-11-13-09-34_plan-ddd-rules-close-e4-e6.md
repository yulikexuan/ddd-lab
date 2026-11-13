# Plan · Close J2 gaps E4–E6 in `guru.ddd.DddRules`

jMolecules leaves E4 (`Optional<Product>` in an aggregate), E5 (`List<Product>` in a value object) and E6 (annotated
`@Entity`, never selected by rule 1) unchecked. Close them with ArchUnit rules; also force typed aggregate roots.

## Helper — types a field refers to

Walk `JavaField.getType()` (ArchUnit 1.5.1): the raw type plus every type argument, wildcard bound and array component,
at any depth. Type variables → erasure. **Stop at `Association`**: keep `Association` itself, skip its type arguments
(`Association<Product, ProductId>` is a reference by id).

## Rules — `DddRules` (run by `ArchitectureTest` via `ArchTests.in`)

| Rule                                               | Gap | Check                                                                                                                                                  | Empty selection |
|----------------------------------------------------|-----|--------------------------------------------------------------------------------------------------------------------------------------------------------|-----------------|
| `ENTITIES_MUST_NOT_HOLD_AGGREGATES`                | E4  | no field declared in an entity/aggregate (typed `Entity` or meta-`@Entity`) refers to an aggregate root (typed or `@AggregateRoot`)                    | fails           |
| `VALUE_TYPES_MUST_NOT_HOLD_ENTITIES_OR_AGGREGATES` | E5  | no field declared in a value type refers to an entity/aggregate                                                                                        | fails           |
| `ENTITIES_MUST_BE_TYPED`                           | E6  | classes annotated directly with `@Entity` must be assignable to `types.Entity`                                                                         | passes          |
| `AGGREGATE_ROOTS_MUST_BE_TYPED`                    | –   | classes annotated directly with `@AggregateRoot` must be assignable to `types.AggregateRoot`; excludes J1's `identity.annotated` and `identity.hybrid` | passes          |

- Direct fields are covered too (overlap with apt / jMolecules rules 2 and 4 is harmless; untestable from source since apt rejects them).
- `allowEmptyShould(true)` on the two typing rules: production has no directly annotated `@Entity`, and only J1's excluded roots.
- Delete the J1 exclusion when those comparison packages go.

## Tests — `DddRulesTest` (nested fixtures)

New accept test (the existing one keeps the 4 old rules; its `AnnotatedAggregate` breaks the typed-root rule):
typed aggregate holding `List<TypedEntity>`, `Map<String, TypedEntity>`, `Optional<TypedId>`,
`List<Association<…>>`; hybrid `@Entity` + `Entity<…>`; hybrid `@AggregateRoot` + `AggregateRoot<…>`; value holding
`List<TypedId>` and `List<Association<…>>`.

New `Rule_Rejects` cases:

| Rule                                               | Fixtures                                                                                              |
|----------------------------------------------------|-------------------------------------------------------------------------------------------------------|
| `ENTITIES_MUST_NOT_HOLD_AGGREGATES`                | `Optional<Agg>` (E4), `Map<Agg, String>` key, `Map<String, List<Agg>>` nested                         |
| `VALUE_TYPES_MUST_NOT_HOLD_ENTITIES_OR_AGGREGATES` | typed VO `List<Agg>` (E5), `@ValueObject` `Optional<TypedEntity>`, `Identifier` `Set<@AggregateRoot>` |
| `ENTITIES_MUST_BE_TYPED`                           | `@Entity` + `@Identity` only (E6)                                                                     |
| `AGGREGATE_ROOTS_MUST_BE_TYPED`                    | existing `AnnotatedAggregate`                                                                         |

`JMoleculesDddRulesTest`'s E4–E6 fixtures stay: they document the jMolecules gaps.

## Docs

- `J2-spec.md`: short section listing the 4 rules; E4–E6 rows note "closed by `DddRules`".
- `J2-ddd-rules.md` line 200: fix "the root may stay annotated". `Entity<T extends AggregateRoot<T, ?>, ID>` forces
  the owning root to be typed (javac).

## Verify

- `mvn test` green (`DddRulesTest`, `ArchitectureTest`, `ModuleStructureTest`, all `StereotypesTest`s).
- Carve-out: drop the exclusion temporarily → `ArchitectureTest` red on J1 `Tenant`s → restore.
