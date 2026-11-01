# Plan · Extract `DddRules`, apply in `StereotypesTest`s

1. New `public class DddRules` (`guru.ddd`, test sources, no `@AnalyzeClasses`): `VALUE_TYPES` + the three
   `VALUE_TYPES_MUST_NOT_*` rules, moved from `DomainRules`. `DomainRules` keeps `DOMAIN_ACCESSING_RULE` only.
2. `ArchitectureTest`: add `DDD_RULES = ArchTests.in(DddRules.class)`.
3. Rename `DomainRulesTest` → `DddRulesTest`.
4. `annotated` / `typed` / `hybrid` `StereotypesTest`: add the three rules to `Ddd_Rules.Model_Satisfies()`.
5. `J1-spec.md` §3: "four `JMoleculesDddRules`" → plus the three `DddRules`.
6. Verify: `mvn verify` green.
