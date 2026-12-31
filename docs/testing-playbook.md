# Testing Playbook

How to design, run, diagnose, and maintain Tiny Fuel tests. Born in Step 2 (domain)
and grows with the next steps (Room → UI → smoke), without rewriting what already holds.

## 1. Testing principles

1. Test **observable rules and contracts**, not internal implementation details.
2. Fastest possible feedback loop, at the lowest suitable layer (`./gradlew test`,
   no device or emulator for domain).
3. Domain invariants (`FillUpValidator`, parsing) tested in **pure Kotlin, with no Android mocks**.
4. Each rejection path (blocking VAL-01..05, confirmation VAL-06..12, invalid parse) is worth
   as much as the happy path — and has its own test.
5. **Deterministic, isolated, and repeatable** tests (clock injected via context, no real
   "now" in validation assertions).
6. Never delete or weaken a valid test just to make the build pass.

## 2. Test taxonomy

| Level | Location | Runtime | Purpose | Status |
| :--- | :--- | :--- | :--- | :--- |
| **Domain unit** | `app/src/test/.../domain/` | JVM (`./gradlew test`) | `FillUpValidator` VAL-01..VAL-12, `MoneyParser` (ISO 4217 exponent, `,`/`.` accepted), `FillUp` derived values (price/liter). Zero mocks, zero Android. | ✅ Step 2 (this playbook) |
| **Repository/Room** | `data/` (instrumented/in-memory tests) | Emulator/device | `fill_up` CRUD, `MAX(odometerKm)` with/without `id` exclusion, entity↔domain mapping. | ⏳ Step 3 |
| **UI Compose** | `ui/` | JVM/Robolectric or instrumented | Fields highlight the first blocking error, single confirmation dialog, `PhotoState`/`LocationState` states, Save never blocked by photo/GPS. | ⏳ Steps 5–8 |
| **Manual smoke** | Galaxy S22 / Android 16 | Real device | Camera, gallery (`Pictures/Abastecimento`), granted/denied permissions, keyboard+edge-to-edge, rotation. | ⏳ Step 9 |

## 3. Commands & execution

```bash
bash scripts/check-boundaries.sh            # domain/ boundary (and --self-test)
./gradlew test                              # fast loop: JVM, no device (fast)
./gradlew lint                              # before finishing any task
./gradlew assembleDebug                     # debug APK
./gradlew installDebug                      # smoke on connected S22
```

In CI (`.github/workflows/ci.yml`): boundary gate (+ self-test) → `test lint assembleDebug`,
on every push/PR — a faithful mirror of the commands above.

## 4. Mandatory patterns

- **Test name cites the rule:** validation methods start with the ID (`VAL-01 …`, `VAL-02 …`),
  in Kotlin backtick format, so rule→test traceability is visible without tooling.
- **Explicit boundaries:** exact thresholds are tested on both sides (e.g., VAL-05 exactly
  at the skew passes, +1 ms blocks; VAL-08 exactly 5,000.00 does not confirm; VAL-10/11 at limits).
- **Edit is its own case:** VAL-02 with `MAX` excluding the record's own `id` has a dedicated test.
- **Two passes:** blocking errors suppress warnings (the confirmation dialog only appears
  when the form is valid) — behavior locked by test.
- **Parse is a boundary:** `MoneyParser` accepts `,`/`.` and thousand separators, applies the
  ISO 4217 exponent of the currency with `HALF_UP`; empty/non-numeric/signed input → `null` (validation blocks).

## 5. Traceability matrix (VAL → tests)

| Rule | Type | Test class |
| :--- | :--- | :--- |
| VAL-01 Odometer empty/≤0 | Block | `FillUpValidatorTest` |
| VAL-02 Odometer < greatest recorded (edit excludes own `id`) | Block | `FillUpValidatorTest` |
| VAL-03 Amount empty/≤0 | Block | `FillUpValidatorTest` |
| VAL-04 Liters empty/≤0 | Block | `FillUpValidatorTest` |
| VAL-05 Date > now + 5 min (exact limit passes) | Block | `FillUpValidatorTest` |
| VAL-06 Odometer equal to last | Confirm | `FillUpValidatorTest` |
| VAL-07 Jump > 1,500 km | Confirm | `FillUpValidatorTest` |
| VAL-08 Amount > 5,000 units of the currency (exact limit passes) | Confirm | `FillUpValidatorTest` |
| VAL-09 Liters > 250 L | Confirm | `FillUpValidatorTest` |
| VAL-10 Liters < 5 L (exact limit passes) | Confirm | `FillUpValidatorTest` |
| VAL-11 Price/liter outside 0.50–5.00 (boundaries pass) | Confirm | `FillUpValidatorTest` |
| VAL-12 Greater odometer dated before the last fill-up | Confirm | `FillUpValidatorTest` |
| Amount/liters parsing (exponents, separators, invalids) | — | `MoneyParserTest` |
| Derived values (price/liter, liters=0) | — | `FillUpTest` |

## 6. Regression checklist (by area — use at each milestone)

| Area | Must verify |
| :--- | :--- |
| Odometer | VAL-01/02/06/07/12; edit does not block against itself; "suggested" = last odometer (Step 5) |
| Amount | VAL-03/08/11; parse `,`/`.`; stored in minor units of the currency **with no conversion** (CAD today) |
| Liters | VAL-04/09/10; `litersMilli` (34.527 → 34527) |
| Date | VAL-05 (5 min skew), VAL-12; persisted in UTC millis |
| Photo | Camera/gallery → MediaStore `Pictures/Abastecimento`; cancel leaves no orphan; deleting record preserves the photo (Steps 6/8) |
| GPS | Granted saves lat/lng; denied/unavailable saves with `null`; never blocks (Step 7) |
| Platform | Smoke on S22/Android 16: keyboard, IME, edge-to-edge, rotation, reopen app with data |

## 7. Definition of Done for Testing

- [ ] New rule/behavior has a test at the right level (pure domain whenever it is a rule).
- [ ] At least one happy path **and** one rejection/confirmation path covered.
- [ ] `bash scripts/check-boundaries.sh` and `--self-test` PASS.
- [ ] `./gradlew test` and `./gradlew lint` green; no valid test weakened.
- [ ] If UI/permissions/camera/GPS changed: smoke described on S22 (or N/A justified).

## 8. Document maintenance

When adding a new test level (Room, UI, smoke), update the taxonomy (§2), the matrix (§5),
and this playbook **in the same change set** — doc-sync is part of "Done" (`AGENTS.md` rule).
