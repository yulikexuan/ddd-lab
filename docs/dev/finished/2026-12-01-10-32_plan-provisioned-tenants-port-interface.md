# Plan: J4, `ProvisionedTenants` becomes a primary-port interface

Decisions (2026-12-01):
- `ProvisionedTenants`: `@PrimaryPort` **interface** in `collaboration.application`; `register`, `contains`, `count`.
- `InMemoryProvisionedTenants`: final class, same package, implements it; **no** type-level stereotype → core via the package's `@Application`.
- Claude: both types as stubs (`TODO J4`), tests, spec. You: implementation.

Verified (jmolecules-archunit 0.33.0, `JMoleculesArchitectureRules.IsStereotype.test`):
- A stereotype comes from the type's own (meta-)annotations or its package; implemented interfaces are ignored.
- So SEMI_STRICT rejects the listener (`@PrimaryAdapter`) if it touches `InMemoryProvisionedTenants` (core); it may use only the port.

## Claude

0. `ProvisionedTenants` → interface (keeps `@PrimaryPort`); `InMemoryProvisionedTenants` stub.
1. `ProvisionedTenantsTest` → `InMemoryProvisionedTenantsTest` (`git mv`): `new InMemoryProvisionedTenants()`, field typed as the port.
2. collaboration `HexagonalArchitectureTest`: `provisionedTenants_Is_A_Primary_Port` also asserts `isInterface()`.
3. No change: `TenantProvisionedListenerTest`, `CollaborationCfgTest`, `TenantProvisioningIT` (they use the port type).
4. `J4-spec.md`: status tables, step 5 row, §1 API, §2 rules, §3 table + one line on stereotype non-inheritance, test-doubles note (no final mock any more).

## You

- Step 5: implement `InMemoryProvisionedTenants`.
- Step 6: `CollaborationCfg`'s `ProvisionedTenants` bean returns `new InMemoryProvisionedTenants()`.

## Verify

`mvn test -Dtest='guru/ddd/collaboration/**/*Test'` compiles; `provisionedTenants_Is_A_Primary_Port_Interface` and `no_Other_Type_Carries_A_Hexagonal_Stereotype` green.
