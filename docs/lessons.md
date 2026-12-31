# Engineering & Debugging Lessons

Durable lessons to avoid repeating mistakes. They come from the upstream repo (`postech-fiap-ml`) and
apply to any Android/Kotlin project. **No "invented Android pain"**: Android-specific sections
are added only when the pain actually happens (and the entry must cite the real error/commit).

## General

- **Zero numbers from memory.** Every number cited in a handoff (test count, SHA, coverage, API
  version) must come from **pasted command output**. Omitting a number is acceptable; inventing one, never.
- **Doc-sync is part of "Done".** Model/validation/visible behavior changed → update the docs in the
  same change set (see the manual map in `AGENTS.md`). A code change that leaves docs stale is not done.
- **No secret and no PII in logs.** Never log precise lat/lng, photo URI/name, or monetary values
  in release builds. No keys/tokens in the repo.
- **Do not touch dependency versions "on the side".** Bumping a version or adding a lib is a decision
  of its own (requires approval) and gets its own commit/PR — never hidden inside a feature.
- **Don't fix what wasn't asked (and don't re-discuss settled debt).** Avoid scope drift; "consciously
  deferred" debt (migrations, backup, etc.) stays parked until intentionally scheduled.

## Debugging (discipline)

- **Research beats trial-and-error.** When the failure is not explainable by local evidence, research
  first (exact error text + component + version) before trying a random fix.
- **Inventory before fixing.** List **all** errors/warnings; fix the easiest ones first (they often
  clear noise) and re-evaluate.
- **One root cause per edit.** Avoid "shotgun" changes. If the symptom is ambiguous, instrument and
  measure before changing behavior.
- **"Done" = the original symptom verified.** Do not stop at "it compiles": reproduce the original
  failure and confirm the symptom is gone.

## Android (add only with real pain)

> Each item below must be born from a real incident in this repo (short error + cause + rule). Until
> then, this section stays as a placeholder — do not fill it with generic theory.

- **Gradle/AGP/Kotlin:** *(add when it happens)*
- **Room/schema/migrations:** *(add when it happens — remember: migrations are deferred)*
- **Compose/UI:** *(add when it happens)*
- **Permissions/camera/MediaStore/GPS:** *(add when it happens)*

## How to add a new lesson

1. Is it **durable** (will it help in 6 months) and not obvious?
2. Write: `context → error/symptom (real) → cause → rule/guardrail`.
3. Put it in the section above (General / Debugging / Android-<topic>).
4. If it becomes an automatable gate, also record it in `AGENTS.md` / the testing playbook.
