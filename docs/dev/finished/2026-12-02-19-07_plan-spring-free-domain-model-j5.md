# Plan: Spring-free domain model (J5) + prompt 5 to J5

Decided 2026-12-02: only `domain..` must be Spring-free, applied in J5 together with `@Transactional` and the REST caller. J4 keeps `core_Is_Spring_Free` as is.

## Steps (J4)

1. Move prompt 5 (who publishes / who clears) to J5: remove from `J4-spec.md` §9 and the note (with its facts); renumber 6 → 5, 7 → 6 (incl. spec §4.3 "note prompt").
2. Note, prompt 4 answer: keep the decorator reasoning; add the J5 line.
3. J5 entry in `docs/iddd/jmolecules/README.md` ("From J4"): the rule change, `@Transactional` + E3 rework, prompt 5 with its facts.
4. No test or code change; no build needed.
5. Update memory `j4-progress`.
