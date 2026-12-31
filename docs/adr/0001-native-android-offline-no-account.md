# ADR-0001 — Native Android, offline, no account/server

- **Status:** Accepted
- **Date:** 2026-05-08
- **Deciders:** Daniel (product/owner) + architecture support

## Context

Tiny Fuel records vehicle fuel fill-ups (odometer, amount, liters, date/time, receipt photo,
and gas station GPS). The dominant use happens at the station, with intermittent connectivity,
on a personal device (reference: Galaxy S22, Android 16). The project is personal, solo,
with no expectation of multi-device or collaboration.

## Decision

- **Native Android** app in **Kotlin + Jetpack Compose** (Material 3), single `app` module.
- **Local-first/offline:** persistence in **Room (SQLite)** on the device. No account, no login,
  no backend, no synchronization, and **no `INTERNET` permission**.
- Architecture in three packages with inward dependencies: `domain/` (pure Kotlin) ← `data/`
  (Room/adapters) and `ui/` (Compose) → `domain/`.
- Minimum platform `minSdk 26`, target/compile 36 (Android 16).

## Rationale

- **Offline is a real requirement**, not a nice-to-have: registering at the station cannot depend on
  network. Local-first removes an entire class of failures and complexity.
- **No account/server** eliminates auth, LGPD/sensitive-data backend, hosting, and sync cost — none of it
  is needed for a single-user personal record.
- **Native + Compose** gives direct access to camera (CameraX), gallery (MediaStore), and location
  (FusedLocation) with good Android 16 integration; the KMP option was rejected (overhead with no gain
  since there is no second platform).
- **Pure-Kotlin `domain/`** keeps validation/calculation testable on the JVM without an emulator and
  enforces the "thin UI" rule.

## Consequences

- **Positive:** works with no signal; simple privacy (data never leaves the device); fast tests in
  `domain/`; low cost (no infra).
- **Negative / trade-offs:** no multi-device backup/sync (deferred, see debt in `AGENTS.md`); no
  automatic sharing; Android-only.
- **Revisit if:** there is a real need for backup/sync or a second platform — at that point reconsider
  an export/backup layer or KMP, without breaking the pure `domain/`.

## References

- `README.md` (stack and architecture)
- `AGENTS.md` (domain purity and no-network rules)
- `docs/data-model-decisions.md`
