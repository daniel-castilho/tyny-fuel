# Tiny Fuel

Native **Android** app (Kotlin + Jetpack Compose) to record vehicle fuel fill-ups:
current odometer, amount, liters, date/time, **receipt photo**, and **gas station location (GPS)**.
Local-first and offline — no account, no server, no mandatory cloud.

> **Status: boilerplate created (Step 1/S1).** Gradle/Android scaffold with the initial screen
> already building; domain, Room, and MVP screens are not implemented yet. See "Current State" below.

## What it does (MVP)

- Record a fill-up with **4 fields + 1 photo**: odometer, amount, liters, date/time, and the receipt
  photo (built-in camera via CameraX or gallery), with GPS location captured on demand.
- Simple fill-up history, with monthly count; tapping opens the detail view (including the receipt).
- Two-level validation (block / confirm) for typing mistakes — a photo or GPS failure
  **never** prevents saving.

## What it does not do (by design)

No gas-station price map, no analytics charts, no trips/continuous GPS tracking, no receipt OCR,
no multiple vehicles, no login/account, and no server.

## Tech Stack (planned)

| Layer | Technology |
| :--- | :--- |
| Language / UI | Kotlin + Jetpack Compose (Material 3) |
| Local persistence | Room (SQLite) — database on device |
| Receipt photo | CameraX (capture) or gallery, saved via MediaStore in `Pictures/Abastecimento` |
| Location | Play Services Location (FusedLocation), on demand |
| Platform | Android 16 (API 36) — reference device: Galaxy S22; `minSdk 26` planned |

No `INTERNET` permission: nothing leaves the device.

## Architecture (target)

Single `app` module, three packages with dependencies pointing inward:

- `domain/` — pure Kotlin: `FillUp` model, `FillUpValidator` (VAL-01..VAL-12), amount/liters
  parsing. Zero `android.*`, Compose, Room, CameraX, or Play Services.
- `data/` — Room, repository, capture adapters (CameraX/MediaStore, FusedLocation).
- `ui/` — Compose screens (`HistoryScreen`, `FillUpFormScreen`, `FillUpDetail`) + thin ViewModels.

The decided data model is in [`docs/data-model-decisions.md`](docs/data-model-decisions.md);
structural decisions are in [`docs/adr/`](docs/adr/).

## Requirements (for development)

- Android Studio (current version) + JDK 21
- Android SDK Platform 36 (Android 16)
- An Android 16 device/emulator for smoke tests (reference: Galaxy S22)

## Getting Started

With JDK 17+ and Android SDK 36 installed, from the repository root:

```bash
./gradlew test            # unit tests (pure domain, no device)
./gradlew lint            # lint before finishing
./gradlew assembleDebug   # debug APK
./gradlew installDebug    # install on a connected device
```

## Current State

- **Phase 0 complete (documentation):** `AGENTS.md`, this README, `CHANGELOG.md`,
  `docs/data-model-decisions.md`, `docs/lessons.md`, ADRs 0001–0003, and the MVP task trio
  (`tasks/001-registrar-abastecimento/`).
- **Boilerplate created (Step 1/S1):** Gradle/Android project (Kotlin + Compose, API 36) with an
  initial screen; build (`assembleDebug`), tests, and lint run on the scaffold.
- **Step 2 (domain) created:** `FillUp`, amount/liters parser (ISO 4217), and `FillUpValidator`
  (VAL-01..VAL-12) with pure unit tests — see `docs/testing-playbook.md`.
- **No Room/MVP screens yet.** Next step: implementation sequence Step 3
  (Room `fill_up` + `FillUpRepository`).

## Roadmap

1. **MVP (task 001):** record/list/edit/delete a fill-up with receipt photo and GPS.
2. Consciously parked (no committed date): multi-currency display/conversion,
   backup strategy, schema migrations — see "Known Technical Debt" in `AGENTS.md`.

## Documentation

| Document | Purpose |
| :--- | :--- |
| `AGENTS.md` | Binding rules for humans + AI (boundaries, doc-sync, conventions) |
| `CHANGELOG.md` | Change history (Keep a Changelog + SemVer) |
| `docs/data-model-decisions.md` | Locked data-model decisions (money, GPS, photo, validations) |
| `docs/lessons.md` | Durable debugging/engineering lessons |
| `docs/coding-standards.md` | Kotlin/Compose conventions and pre-commit checklist |
| `docs/testing-playbook.md` | Test taxonomy, VAL→test matrix, and regression checklist |
| `docs/adr/0001-native-android-offline-no-account.md` | ADR-0001: native Android, offline, no account/server |
| `docs/adr/0002-store-amount-in-local-currency.md` | ADR-0002: amount stored in local currency, no conversion on entry |
| `docs/adr/0003-receipt-photo-in-public-gallery.md` | ADR-0003: receipt photo in public gallery via MediaStore (`_id`) |
| `tasks/001-registrar-abastecimento/spec.md` | MVP spec (flow, validations VAL-01..VAL-12, acceptance) |
| `tasks/001-registrar-abastecimento/backlog.md` | MVP stories S1–S9 |
| `tasks/001-registrar-abastecimento/implementation-sequence.md` | Step-by-step sequence, each with "Done when" |

## Contributing

Personal project, developed solo with AI assistance. Before contributing, read
[`AGENTS.md`](AGENTS.md) — architecture rules, language rule (code/commits in English; docs in
English; UI strings may be pt-BR), and the **doc-sync as part of Done** rule. Do not add a new
dependency without approval.

## License

To be defined (see "Known Technical Debt" in `AGENTS.md`).
