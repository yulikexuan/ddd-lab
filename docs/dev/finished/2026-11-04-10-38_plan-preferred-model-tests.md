# Plan · Tests for the `preferred` identity model + drift rule

`preferred` = typed stereotypes + `@Identity` on `Tenant.id` + `TenantId implements Identifier, ValueObject`.

## 1. New rule — `DddRules.GET_ID_MUST_READ_THE_IDENTITY_FIELD`

- Applies to: classes assignable to `Identifiable` that declare a field meta-annotated `@Identity`.
- Condition: the class's own non-synthetic, no-arg `getId()` has a `GET` access to each such field.
  An inherited `getId()` cannot read a subclass's private field, so superclasses are not searched.
- `allowEmptyShould(true)`: rule only applies when the style is used.
- Out of scope: `@Identity` on a method.
- Picked up automatically by `ArchitectureTest` (`ArchTests.in(DddRules.class)`).

## 2. `DddRulesTest`

- Display name → generic ("DDD Rules Test - ").
- Valid fixture: typed aggregate, `@Identity id`, `getId()` returns `id` → added to the accept set.
- Reject fixtures: `getId()` returns another field; `getId()` returns a new value.

## 3. `preferred/StereotypesTest` (modeled on `typed` + `hybrid`)

- Types: `Tenant` is `AggregateRoot<Tenant, preferred.TenantId>`; exactly one `@Identity` field of type `TenantId`;
  `TenantId` is `Identifier` and `ValueObject`; `FullName` is `ValueObject`.
- ArchUnit: only `@Identity` from `org.jmolecules.ddd.annotation..`; no dependency on `typed`/`annotated`/`hybrid`.
- DDD rules: same list as `typed` + the new rule.
- Modulith: `Tenant` an aggregate root; `FullName` and `TenantId` value types.

## 4. Import bug + behavior tests

- Import was already fixed by the user. Mutation check instead: re-adding it → 3 `StereotypesTest` failures
  (+ `TenantTest` compile errors); drifting `getId()` → new rule fails in `ArchitectureTest` and `StereotypesTest`.
- Copy `TenantTest`, `TenantIdTest`, `FullNameTest` from `typed`, package swapped.

## 5. Docs

- `docs/iddd/jmolecules/typed_model_with_spring_data_jdbc.md` §5: tick the drift-rule item, name the rule.

## Verify

- `mvn test` green.
- Rule rejects both drift fixtures (DddRulesTest).
