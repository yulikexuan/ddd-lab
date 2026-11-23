# Hexagonal architecture with jMolecules

How the jMolecules hexagonal stereotypes turn "ports and adapters" into a rule the build checks.

- Verified against `jmolecules-hexagonal-architecture` 2.0.1, `jmolecules-archunit` 0.33.0 (`JMoleculesArchitectureRules`) and `spring-modulith-core` 2.1.2.
  - §5.2 results come from a throwaway probe run on 2026-11-17.
- Companion to [J3 spec](labs/J3-spec.md) §3–§4. It doesn't answer the J3 note prompts (§9).

---

## 1. Ports and adapters

Cockburn's idea: the application has an **inside** and an **outside**. 
The outside talks to the inside only through **ports**; an **adapter** translates one technology to one port.

| Side                 | Who starts the conversation          | Port is…                                       | Adapter…                                   | Examples                         |
|----------------------|--------------------------------------|------------------------------------------------|--------------------------------------------|----------------------------------|
| Driving (primary)    | the outside (user, client, message)  | an API the application **offers**              | **calls** the port                         | REST controller, message listener, test |
| Driven (secondary)   | the application                      | an interface the application **needs and owns** | **implements** the port (DIP)             | JDBC repository, broker publisher, mail |

```
 driving side                                     inside (core)                                      driven side
 OrderController ─uses─▶ PlaceOrder ◀─implements─ OrderService ─uses─▶ OrderRepository ◀─implements─ JdbcOrderRepository
 @PrimaryAdapter         @PrimaryPort             @Application         @SecondaryPort                @SecondaryAdapter
```

**Every arrow points at a port.** 

**The core never points at an adapter.**

**IDDD ch 4, "Hexagonal or Ports and Adapters" (pp. 125–129):** 
- the same shape, with adapters outside and the application around the domain model inside. 

Two differences in wording:
- Vernon's *Port* is a protocol (HTTP, AMQP), and "we probably are not implementing the Ports ourselves"; his JAX-RS resource is the adapter.
- In jMolecules a port is a **Java type you write** and annotate. 
  - That is the only kind of port a rule can check.

---

## 2. The Vocabulary

Package `org.jmolecules.architecture.hexagonal`:

| Annotation          | Meta-annotated with | Role                                                                     |
|---------------------|---------------------|--------------------------------------------------------------------------|
| `@Application`      | —                   | core: domain model and application services                              |
| `@Port`             | —                   | directly: an *unqualified* port; meta-annotation of every port           |
| `@PrimaryPort`      | `@Port`             | driving port: what the outside may ask the core to do                   |
| `@SecondaryPort`    | `@Port`             | driven port: what the core needs from the outside (repository, publisher) |
| `@Adapter`          | —                   | directly: an *unqualified* adapter; meta-annotation of every adapter     |
| `@PrimaryAdapter`   | `@Adapter`          | drives a primary port (HTTP, message listener)                           |
| `@SecondaryAdapter` | `@Adapter`          | implements a secondary port (database, broker, mail, third party)        |

- **Core** is the inside of the hexagon (`@Application`), not DDD's *Core Domain* (strategic design, IDDD ch 2).
- *Unqualified* means `@Port` / `@Adapter` used directly, with no side. Such a type gets its own layer (§3.1); as a meta-annotation, `@Port` / `@Adapter` also puts every primary and secondary port / adapter in layer `Port` / `Adapter`.
- All are `@Retention(RUNTIME)` and `@Target({PACKAGE, TYPE})`.
- Ports and adapters take optional `name` and `description` attributes, for tooling only.
- **They only declare intent.** On its own, an annotation doesn't make a type a Spring bean or change how it behaves. The ArchUnit rule (§3) is what enforces them.

**Three ways to assign one:**

| Where                  | Scope                                              | Use for                                                                        |
|------------------------|----------------------------------------------------|--------------------------------------------------------------------------------|
| `package-info.java`    | every type in *that* package, not its sub-packages | the default: a package per role                                                |
| on the type            | that type                                          | one type that differs from its package (a port inside a core package)          |
| on your own annotation | every type carrying it                             | team vocabulary, e.g. `@PersistenceAdapter` meta-annotated `@SecondaryAdapter` |

---

## 3. From annotations to a rule

`JMoleculesArchitectureRules.ensureHexagonal(..)` builds an ArchUnit `layeredArchitecture()` (optional layers, only dependencies *between* layers are checked).

### 3.1 Layers

There is one layer per stereotype: `Application`, `Port`, `Port (unqualified)`, `Primary port`, `Secondary port`, `Adapter`, `Adapter (unqualified)`, `Primary adapter` and `Secondary adapter`. 
Two more are added: `Unannotated`, and the annotation types themselves.

A type belongs to a layer when:
1. the type is (meta-)annotated with that stereotype, **or** its **own** package is.
   - Parent packages count only with `StereotypeLookup.defaultLookup().withParentPackageTraversal()`.
2. no *other* hexagonal annotation on the type overrides it. 
   - A `@SecondaryPort` type in an `@Application` package is a secondary port, not core.
3. Meta-annotations count. A `@SecondaryAdapter` type is also in `Adapter`, and a custom `@PersistenceAdapter` works.

A type with no hexagonal annotation on itself or its own package is `Unannotated`. 
- Anyone may use it, and nothing checks what it uses.

### 3.2 Who may use whom

Types may always use types in their own layer, unannotated types and the annotation types.
Beyond that:

| From                     | May always use                                                   | May also use core (`@Application`) at | Probed |
|--------------------------|------------------------------------------------------------------|---------------------------------------|--------|
| `@Application`           | `@PrimaryPort`, `@SecondaryPort`, `@Port`                        | (is core)                             | yes    |
| `@PrimaryPort`           | `@SecondaryPort`, `@Port`                                        | LENIENT                               | yes    |
| `@SecondaryPort`         | `@Port`                                                          | LENIENT, SEMI_STRICT                  | yes    |
| `@Port` (unqualified)    | any port                                                         | never                                 | source |
| `@PrimaryAdapter`        | `@PrimaryPort`, `@Port`, `@Adapter`; `@SecondaryPort` at LENIENT | LENIENT                               | yes    |
| `@SecondaryAdapter`      | `@SecondaryPort`, `@Port`, `@Adapter`                            | LENIENT, SEMI_STRICT                  | yes    |
| `@Adapter` (unqualified) | any port, `@PrimaryAdapter`, `@SecondaryAdapter`                 | LENIENT                               | source |
| unannotated              | anything                                                         | —                                     | yes    |

`@Port` / `@Adapter` in the "may use" column mean the *unqualified* layer.

Read across, three facts fall out:
- **Core → adapter is flagged at every depth.**
- **Adapter → adapter across sides is flagged at every depth.** 
  - A primary or secondary adapter may be used only by an unqualified `@Adapter` or an unannotated type.
- **Depth controls only one thing:** 
  - whether ports and adapters may use core types (and whether a primary adapter may skip to a secondary port). [J3 spec §4](labs/J3-spec.md#4-how-ensurehexagonal-decides) has the depth table.

### 3.3 Overloads and defaults

| Call                                         | Depth     | Lookup                     |
|----------------------------------------------|-----------|----------------------------|
| `ensureHexagonal()`                          | STRICT    | `defaultLookup()`          |
| `ensureHexagonal(depth)`                     | given     | `defaultLookup()`          |
| `ensureHexagonal(lookup)`                    | LENIENT   | given                      |
| `ensureHexagonal(depth, lookup)`             | given     | given                      |
| Modulith `VerificationOptions.defaults()`    | LENIENT   | `defaultLookup()`          |

`StereotypeLookup` options:
- `defaultLookup()`: the type itself plus its own package.
- `.withParentPackageTraversal()` (since 0.30): also parent packages.
- `onMarkerType(name)` / `onMarkerTypeName(Class)`: reads the annotation from a marker *type* with that simple name in the package or a parent package, instead of from `package-info`.

---

## 4. Running it

**Plain ArchUnit** (`archunit-junit5` comes with `jmolecules-starter-test`):

```java
@AnalyzeClasses(packages = "com.example.shop")
class HexagonalTest {
    @ArchTest static final ArchRule hexagonal = ensureHexagonal(SEMI_STRICT);
}
```

**Spring Modulith**, as in [`ModuleStructureTest`](../../../src/test/java/guru/ddd/ModuleStructureTest.java):

```java
modules.verify(VerificationOptions.defaults().andAdditionalVerifications(ensureHexagonal(SEMI_STRICT)));
```

- `defaults()` adds `JMoleculesDddRules.all()` and `ensureHexagonal(LENIENT)` when their artifacts are on the classpath (plus layered and onion rules if those artifacts are present).
- `andAdditionalVerifications` adds to the defaults; `withAdditionalVerifications` **replaces** them, which silently drops the DDD rules.
- LENIENT and SEMI_STRICT both run, so anything both flag is reported by each. That's why J3's E1 shows ×4.

**Testing the rule itself:** `rule.evaluate(classes)` returns the violations instead of throwing (`check` throws). 
[`JMoleculesArchitectureRulesTest`](../../../src/test/java/guru/ddd/JMoleculesArchitectureRulesTest.java) compares the origin classes of the violations.

---

## 5. Worked example

### 5.1 Mapped onto `identityaccess`

This is the **J3 target** from [J3 spec §3](labs/J3-spec.md#3-stereotypes-real-model-hexagonalarchitecturetest). 
It is not in `src/main` yet: no `package-info` and no `@SecondaryPort` are there.

| Package / type                   | Stereotype                     | Role in the hexagon                                                       |
|----------------------------------|--------------------------------|---------------------------------------------------------------------------|
| `domain.model.identity`          | `@Application` (package)       | core: `Tenant`, `TenantId`, `FullName`                                    |
| `TenantRepository`               | `@SecondaryPort` (type)        | driven port, owned by the core                                            |
| `application`                    | `@Application` (package)       | core: `TenantApplicationService`                                          |
| `port.adapter.persistence`       | `@SecondaryAdapter` (package)  | `InMemoryTenantRepository`                                                |
| `config`                         | none                           | composition root. Being unannotated is what lets it wire adapters to services |
| primary side                     | —                              | none until J5                                                             |

### 5.2 A made-up `shop`, probed

```
shop.domain.model                  @Application      (package-info)
    Order
    OrderRepository                @SecondaryPort    void save(Order)
shop.application                   @Application      (package-info)
    PlaceOrder                     @PrimaryPort      Order place(String)
    OrderService                   implements PlaceOrder, uses OrderRepository
shop.port.adapter.web              @PrimaryAdapter   (package-info)
    OrderController                uses PlaceOrder, ignores the returned Order
shop.port.adapter.persistence      @SecondaryAdapter (package-info)
    JdbcOrderRepository            implements OrderRepository
shop.port.adapter.cache            (no package-info)
    @PersistenceAdapter            custom annotation, meta-annotated @SecondaryAdapter
    CachingOrderRepository         @PersistenceAdapter, implements OrderRepository
shop.config                        (unannotated)
    ShopConfig                     new OrderController(new OrderService(new JdbcOrderRepository()))
```

Violating classes were added one dependency each (a field, unless noted). ✗ = flagged; the number is the message count.

| Origin                   | Depends on                     | Kind                              | LENIENT | SEMI_STRICT | STRICT |
|--------------------------|--------------------------------|-----------------------------------|---------|-------------|--------|
| `OrderToAdapter` (core)  | `JdbcOrderRepository`          | core → adapter                    | ✗ 2     | ✗ 2         | ✗ 2    |
| `ControllerToJdbc`       | `JdbcOrderRepository`          | primary → secondary adapter       | ✗ 2     | ✗ 2         | ✗ 2    |
| `PlaceOrder`             | `Order` (return type)          | primary port → core               | ✓       | ✗ 1         | ✗ 1    |
| `ControllerToCore`       | `Order`                        | primary adapter → core            | ✓       | ✗ 1         | ✗ 1    |
| `ControllerToRepository` | `OrderRepository`              | primary adapter → secondary port  | ✓       | ✗ 1         | ✗ 1    |
| `OrderRepository`        | `Order` (parameter)            | secondary port → core             | ✓       | ✓           | ✗ 1    |
| `JdbcOrderRepository`    | `Order` (parameter)            | secondary adapter → core          | ✓       | ✓           | ✗ 1    |
| `CachingOrderRepository` | `Order` (parameter)            | custom meta-annotated adapter → core | ✓    | ✓           | ✗ 1    |

Never flagged: `Order`, `OrderService`, `OrderController`, `ShopConfig`.

The messages name the member and the offending type:

```
Field <…OrderToAdapter.repository> has type <…JdbcOrderRepository>
Method <…PlaceOrder.place(java.lang.String)> has return type <…Order>
Method <…OrderRepository.save(…Order)> has parameter of type <…Order>
```

What the probe shows:
- **Double reports** come from the two rule sides: "may only access" on the origin and "may only be accessed by" on the adapter.
- **Signatures are dependencies.** The ports and adapters are flagged for `Order` in a parameter or return type, not only for fields.
- **`OrderController` passes only because it ignores the returned `Order`.** Assigning it to a field, passing it on, or calling a method on it would be a dependency on core.
- **Meta-annotation works.** `CachingOrderRepository` has no `package-info`, yet it is checked as a secondary adapter.
- **The composition root must stay unannotated** (or be an unqualified `@Adapter`). Otherwise it couldn't construct `JdbcOrderRepository`.

---

## 6. Pitfalls

- **Sub-packages don't inherit.** By default, `domain.model.sub` is unannotated and therefore unchecked. [`DomainRules`](../../../src/test/java/guru/ddd/DomainRules.java) catches this by package name (J3 §4, fixture `SubPackageToAdapter`).
- **Unannotated means unchecked in both directions.** Forget one `package-info` and its types pass silently (J3 E2).
- **`ensureHexagonal()` is STRICT**, but the `lookup` overload and Modulith's defaults are LENIENT.
- **`with…` vs `and…`:** `withAdditionalVerifications` drops the DDD rules (J3 E4).
- **Stale classes:** after deleting a `package-info` or a type, run `mvn clean …`. ArchUnit and Modulith read whatever is in `target/`.
- **Keep Spring out of the core:** the annotations don't wire anything, so use `@Bean` in `config` (J3 `core_Is_Spring_Free`).

---

## 7. Further reading

- [`xmolecules/jmolecules`](https://github.com/xmolecules/jmolecules): the hexagonal annotations' source, whose Javadoc is the spec.
- [`jmolecules-integrations` / `jmolecules-archunit`](https://github.com/xmolecules/jmolecules-integrations): `JMoleculesArchitectureRules`.
- [Cockburn, Hexagonal Architecture](https://alistair.cockburn.us/hexagonal-architecture/).
- IDDD ch 4, "Hexagonal or Ports and Adapters", pp. 125–129.
- [Spring Modulith: Verification](https://docs.spring.io/spring-modulith/reference/verification.html).
