# AGENTS.md — Guidelines for AI & Human Contributors

**Tiny Fuel** — native **Android** app (Kotlin + Jetpack Compose) to record vehicle fuel fill-ups:
current odometer, amount, liters, date/time, **receipt photo**, and **gas station location (GPS)**.
It is **local-first/offline**: no account, no server, and no `INTERNET` permission. Data stays on
the device only (local database + photo in the gallery).

- **Repository:** `daniel-castilho/tyny-fuel`
- **Target platform:** Android 16 (API 36) on Galaxy S22; `minSdk 26` planned (confirm in scaffold).
- **Current state:** boilerplate created (Step 1/S1) — Gradle/Android scaffold with the initial
  screen; domain, data, and MVP screens not implemented yet (task 001). See `README.md` →
  "Current State".

Sources of truth: `README.md`, `docs/data-model-decisions.md`,
`tasks/001-registrar-abastecimento/spec.md`, `build.gradle.kts`,
`settings.gradle.kts`, and `AndroidManifest.xml`. Re-read the relevant parts before starting any task.

> **Scope of this file:** this documents the **target** architecture and standards we are building
> toward, not only the current on-disk code. Where the code does **not** yet conform, the gap is
> tracked in [Known Technical Debt](#-known-technical-debt) and must not be silently ignored.

---

## 🚫 Critical Rules (Never Violate)

1. **Domain Purity (pure Kotlin):** the `domain/` package (`FillUp` model, `FillUpValidator`,
   amount/liters parsing) is **pure Kotlin** — it never imports `android.*`,
   `androidx.compose.*`, `androidx.room.*`, `androidx.camera.*`, or
   `com.google.android.gms.*` (FusedLocation). It depends only on the language/stdlib and its own types.

   _Verification commands before declaring a task done (the `--self-test` proves the gate
   actually catches violations — run both):_

   ```bash
   bash scripts/check-boundaries.sh            # must PASS (0 violations in domain/)
   bash scripts/check-boundaries.sh --self-test  # must PASS: proves the gate catches violations
   ```

   _Must return 0 matches._

2. **Thin UI:** Compose screens only render state and dispatch events. Business rules and validation
   live in `domain/` (and orchestration in the ViewModel). The Room entity (`@Entity`) **must not leak**
   from `data/` to `ui/` or `domain/` — map to the domain model at the boundary.

3. **No Unapproved Dependencies:** do not add or remove a dependency (`build.gradle.kts`) without
   explicit human approval. Already approved in the design: Jetpack Compose (Material 3), Room
   (SQLite), CameraX, Play Services Location (FusedLocation), and Kotlin coroutines. Boundary
   check: any new network/server dependency is **out** of the current design.

4. **Privacy & Logs:** never log precise latitude/longitude, photo URI or name, or monetary
   values in release logs. **A photo or GPS failure never blocks saving** — the record is
   saved with `photoMediaId = null` / `latitude = null` (see `docs/data-model-decisions.md`).

5. **Invariants Live in the Domain:** money stored as `amountMinor` + `currencyCode` (ISO 4217)
   **in the local currency, with no conversion on entry**; exponent comes from the currency (not a fixed "cents");
   liters in `litersMilli` (mL); monotonic odometer is a **validation** (excluding the record's own `id` on
   edit), not a DB constraint; derived fields (price/liter etc.) are **not** stored.

6. **Doc Sync is Part of Done:** after any milestone (new feature, behavior change,
   debt resolution) the same change set — or the immediate next commit — MUST update:
   1. `README.md` → "Current State" / "Roadmap"
   2. `CHANGELOG.md` → `[Unreleased]` entry (Keep a Changelog)
   3. `AGENTS.md` → "Known Technical Debt" (add or clear)
   4. If model/validation changed: `docs/data-model-decisions.md`; if flow changed:
      `tasks/001-registrar-abastecimento/spec.md`
   _Work is NOT done while documentation describes a stale state._

7. **Test Suite Integrity:** `./gradlew test` and `./gradlew lint` must pass before concluding
   any task. Domain tests are pure Kotlin (no Android mocks); never weaken a
   valid test to make a change pass. Validation test names cite the rule ID
   (e.g., `VAL-02`) — see the task spec.

8. **No Push or Release Without the Human Asking:** do not push, publish, or create a tag
   without explicit human request.

**Language (binding rule):** code identifiers, code comments, and commit messages in **English**;
repository documentation (`README.md`, `docs/`, `tasks/`, `AGENTS.md`, `CHANGELOG.md`) in
**English (100%)**; UI strings may remain in **pt-BR**. Follow this strictly going forward.

---

## 🛠️ Commands Matrix

| Purpose | Command | Notes |
| :--- | :--- | :--- |
| Unit tests (domain + repository) | `./gradlew test` | fast loop, no device |
| Lint | `./gradlew lint` | before finishing |
| Build debug | `./gradlew assembleDebug` | APK |
| Install on device (S22) | `./gradlew installDebug` | manual smoke on Android 16 |

> Requires JDK 17+ and Android SDK 36 (`platforms;android-36`, `build-tools;36.0.0`).
> Architecture boundary check: `scripts/check-boundaries.sh` (rule 1 above).

---

## 🏗️ Architecture & Layer Responsibilities (target)

Single `app` module, three packages, dependencies always pointing inward (`ui` → `domain` ← `data`):

```
app/src/main/java/<package>/
├── domain/    # Pure Kotlin: FillUp, FillUpValidator (VAL-01..VAL-12), amount/liters
│              #   parsing (accept "," and "."), limit constants. Zero Android.
├── data/      # Room (@Entity FillUpEntity, DAO, Database), repository implementation,
│              #   capture adapters: CameraX + MediaStore (photo), FusedLocation (GPS).
└── ui/        # Compose: HistoryScreen, FillUpFormScreen (create/edit), FillUpDetail;
               #   thin ViewModels + UiState. No rules here.
```

- **domain** knows nothing about Room, Compose, CameraX, or Play Services.
- **data** translates between the domain model and Room/MediaStore/Location.
- **ui** consumes state (`FillUpFormUiState`, `PhotoState`, `LocationState`) and only dispatches actions.

---

## 📐 Conventions & Standards (Kotlin/Compose)

- 4 spaces, no tabs. No wildcard imports in `domain/`/`data`
  (in `ui/`/Compose, the usual Material 3 wildcards are tolerated).
- Naming: model `FillUp`; screens `*Screen`; ViewModels `*ViewModel`; repository
  `FillUpRepository` (interface in `domain`, implementation in `data`).
- No magic numbers: validation limits (VAL-06..VAL-12) and currency exponents are named constants.
- The only place that uses `BigDecimal` is the input boundary (parse text → `Long` in minor
  units); the rest of the code works with `Long`/`Int`.
- Comments explain **why**, not what. Javadoc/KDoc only where the purpose is not obvious from the name.

---

## 🧪 Testing Strategy

- **Domain (JUnit, pure):** `FillUpValidator` — all VAL-01..VAL-12, including the edit case that
  excludes the record's own `id` from the monotonicity check; parsing accepting `,` and `.`.
- **Repository/Room:** in-memory database (instrumented/emulator when scaffold exists).
- **UI Compose:** fields, errors that highlight the field, photo (`PhotoState`) and GPS
  (`LocationState`) states.
- **Manual smoke on S22/Android 16:** camera, gallery, denied permissions, keyboard opening/closing.
- Full design focus (testing playbook) lands together with the first code — as per the
  earlier analysis that originated this Phase 0.

---

## 📝 Commit & Git Standards

Conventional Commits, in English, imperative:

- `feat(fill-up): add receipt photo capture with CameraX`
- `fix(validation): exclude self id from odometer monotonicity check (VAL-02)`
- `docs: record currency storage decision in ADR-0002`
- `test:` / `refactor:` / `chore:` same

Small, focused commits. **Do not push without the human asking** (rule 8).

---

## 🏷️ Releases

- Follow [Keep a Changelog](https://keepachangelog.com/) + SemVer starting from the first tag.
- Promote `[Unreleased]` → version in `CHANGELOG.md`, update "Current State" in `README.md` and
  this debt section — all in the same change set.
- Annotated tag only on a milestone with Definition of Done met **and** explicit human request.

---

## 📑 Known Technical Debt

Items **consciously deferred** (do not "fix" silently; do not introduce new violations):

1. **Schema migrations (Room):** deferred by explicit decision — do not discuss/implement for now.
2. **Multi-currency display / conversion:** storage already keeps `amountMinor` + `currencyCode` with
   no conversion; display currency and rate choice will be a future decision, always a display calculation.
3. **Backup:** none for now — local only (explicit design decision).
4. **Repository license:** to be decided by the human.
5. **Scaffold/domain:** created (Steps 1–2); Room and MVP screens (Steps 3–9) not implemented yet.

---

## 📑 Manual doc-impact map

Before concluding any change, ask (no script for now):

- Touched **Room entity/DAO**? → update `docs/data-model-decisions.md`.
- Touched **flow/validation**? → update `tasks/001-registrar-abastecimento/spec.md`.
- Touched **version/visible behavior**? → `CHANGELOG.md` (`[Unreleased]`) + "Current State" in `README.md`.
- None of those? → proceed (and if drift repeats, then automate a gate).

---

## 🔍 Operational Discipline & Debugging Guidelines

- **Research beats trial-and-error:** when a failure cannot be explained by local evidence, research
  first (exact error text + component + version). Inventory **all** errors and fix the
  easiest ones first; one root cause per edit. Details in `docs/lessons.md`.
- **Zero-from-memory:** every number cited in a handoff (test count, SHA, API version)
  comes from **pasted command output**, never from memory. Omitting a number is acceptable; inventing one is never.
