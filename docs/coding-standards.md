# Coding Standards — Kotlin / Jetpack Compose (Tiny Fuel)

Day-to-day conventions, based on the real scaffold (Steps 1–2). For tests, see
`docs/testing-playbook.md` (and section 7 below).

## 1. Tooling & versions (single source: `gradle/libs.versions.toml`)

| Piece | Version locked in the scaffold |
| :--- | :--- |
| JDK (build) | 17+ (CI uses Temurin 17; local development may use 21) |
| Gradle (wrapper) | 8.13 |
| Android Gradle Plugin | 8.13.0 |
| Kotlin | 2.2.20 (+ Compose plugin) |
| Jetpack Compose | BOM 2025.09.00 (Material 3) |
| SDK | compileSdk/targetSdk 36 (Android 16), minSdk 26 |

- A new dependency or version **only via `gradle/libs.versions.toml`** — and only with approval
  (`AGENTS.md` rule 3). No inline versions in `build.gradle.kts`.
- Dependencies already approved in the design, not added yet (they come in their steps):
  Room (Step 3), CameraX + `PickVisualMedia` (Step 6), FusedLocation (Step 7).

## 2. Package structure

```
app/src/main/java/com/danielcastilho/tinyfuel/
├── domain/   # Pure Kotlin: FillUp, FillUpValidator (VAL-01..VAL-12), parsing.
│             #   ZERO android.*, Compose, Room, CameraX, Play Services.
├── data/     # Room, repository (impl), capture adapters (CameraX/MediaStore, GPS).
└── ui/       # Compose: screens + thin ViewModels + UiState.
```

Dependencies point inward: `ui` → `domain` ← `data`. The Room entity never leaves `data/`.

## 3. Naming & Kotlin style

- 4 spaces, no tabs; `kotlin.code.style=official` is already set in `gradle.properties`.
- Types `PascalCase`; screens `*Screen`; ViewModels `*ViewModel`; file = main type.
- No wildcard imports in `domain/`/`data/`; in `ui/` (Compose), the usual Material 3/layout wildcards are tolerated.
- Zero magic numbers: limits for VAL-06..VAL-12 rules and currency exponents are named constants in `domain/`.
- Comments explain **why**; KDoc only where the purpose is not obvious from the name.
- Identifiers, comments, and commit messages in **English** (UI strings may be pt-BR; docs are 100% English).

## 4. Domain (non-negotiable rules)

- `FillUpValidator` is pure Kotlin and deterministic: it receives the draft (and the last odometer / the
  `MAX` excluding the record's own `id` on edit) and returns blocking errors × confirmation warnings.
- Money: `BigDecimal` **only** at the parse boundary (accept `,`/`.`), producing
  `amountMinor: Long` + `currencyCode` (ISO 4217 exponent for the currency). No `Float`/`Double` for money.
- Liters in `litersMilli: Long`; odometer `Int`; instants in UTC millis (`Long`).
- Derived fields (price/liter etc.) are computed, never persisted.

## 5. UI (Compose/Material 3)

- Screen = state function + events; ViewModel orchestrates; rules/validation live outside the screen.
- Immutable `UiState` (`data class` + `copy`); saved state survives rotation (ViewModel/SavedStateHandle).
- Correct keyboards per field (`KeyboardType.Number`/`Decimal`, chained `Next` IME);
  footer with Save uses `navigationBarsPadding()` + `imePadding()` (edge-to-edge, Android 16).
- Photo/GPS are states (`PhotoState`/`LocationState`) and **never** block Save.

## 6. Errors, logs & privacy

- Never log precise lat/lng, photo URI/name, or monetary values in release builds.
- Capture failure (camera, media, GPS) degrades to `null`/`Failed`/`Missing` with a recovery path
  ("Attach another", "recapture"), never to a crash nor to blocking save.
- No `INTERNET`, no secrets in the repo; minimal permissions, on demand (camera only when photographing).

## 7. Tests (summary — detail in `docs/testing-playbook.md`)

- **Domain (JUnit, no Android):** `FillUpValidator` VAL-01..VAL-12 and parsing; test name cites the rule ID.
- **Repository/Room:** in-memory database. **UI:** field/photo/GPS states. **Smoke:** S22/Android 16.
- Never weaken a valid test to make a change pass; `./gradlew test` + `lint` green before finishing.

## 8. Documentation & versioning

- Doc-sync as part of "Done" (manual map in `AGENTS.md`): model/validation → `docs/data-model-decisions.md`;
  flow → task spec; milestone → `README.md`/`CHANGELOG.md`/`AGENTS.md`.
- Conventional Commits in English (`feat(fill-up): ...`), small commits.
- **Do not push or create a tag without the human asking.**

## Quick pre-commit checklist

- [ ] `bash scripts/check-boundaries.sh` **and** `--self-test` PASS (pure domain)
- [ ] No new dependency without approval; versions only in `gradle/libs.versions.toml`
- [ ] No wildcard import outside `ui/`; layout follows `domain/` `data/` `ui/`
- [ ] Invariant/validation in `domain/` (not in the screen); VAL limits as named constants
- [ ] Room entity did not leak to `ui/`/`domain/`; `BigDecimal` only in parsing
- [ ] Photo/GPS remain never-blocking; no sensitive log in the diff
- [ ] Test for the new behavior (VAL-xx in the name when it is a validation rule)
- [ ] `./gradlew test lint assembleDebug` green
- [ ] Doc-sync done (CHANGELOG/README/AGENTS and, if applicable, data-model/spec)
