# Changelog

All notable changes to Tiny Fuel will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/); this project
intends to follow [Semantic Versioning](https://semver.org/) starting from its first tag.

## [Unreleased]

### Changed

- **Documentation language rule:** repository documentation (`README.md`, `docs/`, `tasks/`,
  `AGENTS.md`, `CHANGELOG.md`) is now English-only (100%); code identifiers/comments/commits remain
  in English; UI strings may remain in pt-BR. Existing docs translated to English.

### Added

- **Documentation foundation (Phase 0)** — repo created while still in design/spec phase, no code:
  - `AGENTS.md` — binding rules (pure `domain/`, thin UI, no new dependency without
    approval, doc-sync as part of "Done", parked technical debt)
  - `README.md` — overview, planned stack, target architecture, Current State and Roadmap
  - `docs/data-model-decisions.md` — locked `fill_up` data-model decisions (money in local
    currency, nullable on-demand GPS, receipt photo via MediaStore `_id`, two-level validations)
  - `docs/lessons.md` — carried-over debugging discipline; Android lessons to be filled in when
    real pain happens
  - `docs/adr/0001` — native Android, offline, no account/server
  - `docs/adr/0002` — amount stored in local currency (`amountMinor` + `currencyCode`), no
    conversion on entry
  - `docs/adr/0003` — receipt photo in public gallery via MediaStore, storing the `_id`
  - `tasks/001-registrar-abastecimento/` — MVP spec (VAL-01..VAL-12 rules), backlog (S1–S9), and
    step-by-step implementation sequence with "Done when"

- **Android boilerplate (Step 1/S1)** — Gradle/Android scaffold created: single `app` module
  (Kotlin 2.2.20 + Compose BOM 2025.09.00/Material 3, AGP 8.13.0, Gradle wrapper 8.13,
  compileSdk/targetSdk 36, minSdk 26, **no `INTERNET` permission**), `domain/` and
  `data/` packages as placeholders and `ui/MainActivity` with the initial screen (edge-to-edge).
  Verified: `./gradlew test lint assembleDebug` green (debug APK generated); device smoke pending.
- **Lean Phase 1 infrastructure** — boundary gate `scripts/check-boundaries.sh`
  (+ `--self-test`), GitHub Actions CI (boundary gate + `test`/`lint`/`assembleDebug`),
  Dependabot (Gradle + Actions), PR template, and `docs/coding-standards.md` based on the real scaffold.

- **Domain layer (Step 2/S3)** — `FillUp` (pure Kotlin model), `MoneyParser` (amount/liters
  parsing by ISO 4217 exponent, `,`/`.` accepted) and `FillUpValidator` (VAL-01..VAL-12,
  blocking vs confirmation), with JUnit tests named per rule; `docs/testing-playbook.md`
  added. No Room/UI yet (Steps 3+).
