# Persisting the typed jMolecules model with Spring Data JDBC

Study notes from week J1, written on 2026-11-04. They feed [Week J5](README.md#week-j5--integrations--identityaccess) and IDDD Weeks 5, 6, 10 and 12.

The question these notes answer: can a `typed` aggregate (`Tenant implements AggregateRoot<Tenant, TenantId>`) also carry `@Identity`, and can Spring Data JDBC persist it directly, with no separate persistence model?

Versions: Spring Boot 4.1.2, Spring Data Commons / Relational 4.1.2, jMolecules core 2.0.1, jMolecules integrations 0.33.0.

How sure each point is:
- ✅ checked here, by reading library source, running `javap` or running tests in this repo
- 📄 taken from the official docs or the jMolecules readmes; not run here
- ❓ still open

---

## 1. `@Identity` on a typed aggregate

- ✅ **jMolecules allows it.** javac, jmolecules-apt and `JMoleculesDddRules` all accept it.
  - The only failing test is this lab's own rule, `typed.StereotypesTest.Type_Model_Carries_No_Ddd_Annotation`. That rule keeps `typed` free of annotations so the three styles stay comparable.
- ✅ **What the javadoc says:** `@Identity` "declares a field (or a getter) … to constitute the identity", and it is "primarily used in AggregateRoot and Entity types". It does not restrict the annotation to the annotation-based model.
- **It adds nothing to the DDD meaning.** `Identifiable.getId()` already declares the identity in the type model.
- **Risk of drift.** `getId()` and `@Identity` declare the identity twice. `DddRules.GET_ID_MUST_READ_THE_IDENTITY_FIELD` checks that `getId()` reads the `@Identity` field.
- **Why add it anyway:** persistence. See §2.1.

## 2. What Spring Data JDBC does with a typed aggregate

### 2.1 Finding the id ✅

- `AnnotationBasedPersistentProperty` (Spring Data Commons) treats a property as the id if it has `@Id` or jMolecules `@Identity`.
  - It loads `@Identity` reflectively, only when that annotation is on the classpath.
- `BasicRelationalPersistentProperty` (Spring Data JDBC) does not override `isIdProperty()`. I checked with `javap`.
- **So `getId()` alone is invisible to the mapping.** You need `@Identity`, `@Id` or ByteBuddy.

### 2.2 Converting the typed id to a column and back ✅ (source) · ❓ (not run)

- **Registration:** Spring Data Commons registers jmolecules-spring's converters itself. `JMoleculesConverters.getConvertersToRegister()` adds them to `CustomConversions` when `jmolecules-spring` is on the classpath. Here it comes in through `jmolecules-starter-ddd`, so no manual `JdbcCustomConversions` is needed.
- **jmolecules-spring's own autoconfig** covers only Jackson and Web (see its `AutoConfiguration.imports`). The Spring Data side comes from Spring Data Commons.
- **Writing:** `IdentifierToPrimitivesConverter` takes the first non-static field of type `String` or `UUID`.
- **Reading:** `PrimitivesToIdentifierConverter` looks for a static `of(String)` or `of(UUID)` first, converting the argument if needed. If there is none, it falls back to any constructor with one argument.
  - So `TenantId.of(UUID)` works, and so would the record's canonical constructor `TenantId(String)`.
  - A static `of(..)` makes the intent explicit, but it is not strictly required.
- ❓ **An old bug.** spring-data-commons#3118 / jmolecules-integrations#246: the converter registered both String and UUID as write targets, in random order, so saves failed intermittently. It was reported on Boot 3.3.1 with integrations 0.20.0 and is probably fixed in 0.33.0. Confirm with a round-trip test.

### 2.3 Creating the object when loading ✅ / 📄

- 📄 **Which constructor:** a single non-zero-argument constructor whose parameter names match the column names is used. More than one such constructor throws an exception, unless one is marked `@PersistenceCreator`.
- ✅ **Parameter names:** matching needs them in the compiled class. The Boot parent compiles with `-parameters`, and `typed/Tenant.class` has the `MethodParameters` attribute.
- 📄 **Field access:** Spring Data reads and writes fields directly, so private fields without setters are fine.
- 📄 **Transient properties** cannot be constructor parameters.

### 2.4 Insert vs. update: the trap 📄

- **The rule:** if the id is `null` (or `0` for a primitive), the aggregate is new; otherwise it is assumed to exist already.
- **What goes wrong:** the application assigns the id when it creates the aggregate (a UUID), so `save()` issues an UPDATE. The UPDATE matches no rows and fails. ❓ The exact exception is not confirmed.

| Option                               | Effect on the domain code   | Notes                                                                                                                                                                |
|--------------------------------------|-----------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `@Version Long version`              | one Spring annotation       | A `null` version means new. Adds optimistic locking, like the `concurrencyVersion` in IDDD's `ConcurrencySafeEntity`.                                                 |
| jmolecules-bytebuddy JDBC plugin     | nothing in the source       | Rewrites the bytecode at build time: `@Id` on the identifier, `@Table` if missing, and `Persistable` with a transient "new" flag. jmolecules-spring's `NotNewCallback` clears the flag after load or save. |
| `JdbcAggregateTemplate.insert(..)`   | none                        | Called explicitly in a repository adapter instead of `save()`.                                                                                                       |
| implement `Persistable` by hand      | a Spring interface          | Avoid: it puts Spring in the domain.                                                                                                                                 |
| `BeforeConvertCallback`              | none                        | Meant for generating an id when it is `null`. It does not help when the id is set at construction.                                                                   |

✅ jmolecules-spring 0.33.0 ships `jdbc.NotNewCallback` (`AfterConvertCallback` + `AfterSaveCallback`). It only works on `data.MutablePersistable`, which ByteBuddy adds to the class. ByteBuddy is not in the pom yet.

### 2.5 Value objects 📄

- **Without `@Embedded`**, a non-simple property is mapped as a one-to-one reference to another entity, stored in a separate table.
- **With `@Embedded`:**
  - `@Embedded.Nullable` or `@Embedded.Empty` choose whether an all-null set of columns loads as `null` or as an empty object.
  - `prefix` keeps the column names apart when the same value object type appears twice in one entity.
- **Converters** only map one value to one column: "Conversion between complex objects and multiple columns isn't supported." So a multi-field value object like `FullName` needs `@Embedded`, while a single-field one can use a converter.
- **ByteBuddy's JDBC plugin** does not add `@Embedded`.

## 3. Is `typed` harder to persist than `annotated`?

No. Both models hit the same three issues: how the id is found (§2.1), insert vs. update (§2.4) and `@Embedded` (§2.5).

## 4. Recommended setup, for now

- **`typed` + `@Identity` + `@Version`, with `@Embedded` on multi-field value objects.**
  - This puts two Spring annotations in the domain and needs no bytecode rewriting.
- **Alternative: ByteBuddy.** It adds `@Id` itself, so drop `@Identity`. Decide in J5 after comparing `javap -v` output before and after.

## 5. Open questions, to verify in J5 / Week 12

- [ ] With `@Version`, saving a new aggregate runs an INSERT, and saving it again runs an UPDATE that increments the version.
- [ ] Which exception an UPDATE that matches no rows throws.
- [ ] `TenantId` round-trip with a `varchar` column and with a `uuid` column (bug #3118).
- [ ] Which bytecode ByteBuddy adds (`javap -v`, before and after).
- [x] An ArchUnit rule that the `@Identity` field is the one `getId()` returns: `DddRules.GET_ID_MUST_READ_THE_IDENTITY_FIELD` (2026-11-04). The `preferred` package uses `typed` + `@Identity`.

## 6. Where this is scheduled

| Track / week                       | Persistence topic                                                                                            |
|------------------------------------|--------------------------------------------------------------------------------------------------------------|
| J5 · Integrations                  | Persist `Tenant` with its typed `TenantId`: `schema.sql`, `@DataJdbcTest` on Zonky; try ByteBuddy on a throwaway branch |
| IDDD Week 5 · Entities             | Spring Data JDBC converters for typed ids                                                                    |
| IDDD Week 6 · Value Objects        | `@Embedded` value objects                                                                                    |
| IDDD Week 10 · Aggregates          | `AggregateReference`, `@Version`, a concurrency test                                                         |
| IDDD Week 12 · Repositories        | persistence-oriented `save()`, `schema.sql`, `@DataJdbcTest` + Zonky                                         |

## Sources

Library source code read (all ✅):
- `org.springframework.data.mapping.model.AnnotationBasedPersistentProperty` (spring-data-commons 4.1.2)
- `org.springframework.data.convert.JMoleculesConverters` (spring-data-commons 4.1.2)
- `org.jmolecules.spring.{PrimitivesToIdentifierConverter, IdentifierToPrimitivesConverter}`, `jdbc.NotNewCallback`, `data.MutablePersistable` (jmolecules-spring 0.33.0)
- `org.jmolecules.ddd.annotation.Identity` (jmolecules-ddd 2.0.1)

Docs (📄):
- [Spring Data JDBC: Mapping](https://docs.spring.io/spring-data/relational/reference/jdbc/mapping.html): converters, `@Embedded`, embedded ids, object creation
- [Spring Data JDBC: Entity Persistence](https://docs.spring.io/spring-data/relational/reference/jdbc/entity-persistence.html): `@Version`, ID generation
- [Spring Data JDBC: Entity State Detection](https://docs.spring.io/spring-data/relational/reference/repositories/core-concepts.html#is-new-state-detection)
- [Spring Data JDBC: Callbacks](https://docs.spring.io/spring-data/relational/reference/jdbc/events.html)
- [jmolecules-integrations README](https://github.com/xmolecules/jmolecules-integrations) and its [`JMoleculesSpringDataJdbcPlugin`](https://github.com/xmolecules/jmolecules-integrations/blob/main/jmolecules-bytebuddy/src/main/java/org/jmolecules/bytebuddy/JMoleculesSpringDataJdbcPlugin.java)
- [spring-data-commons#3118](https://github.com/spring-projects/spring-data-commons/issues/3118)
