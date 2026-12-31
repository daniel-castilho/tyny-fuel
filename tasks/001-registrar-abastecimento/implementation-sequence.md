# Record Fill-up — Implementation Sequence

**Companions:** `spec.md` · `backlog.md` · `dev-prompt.md` (future)
**Rule:** Finish each step's "Done when" before moving to the next. Do not invent scope.

> Steps marked ✅ are already done (real code in `main`; see "Current State" in `README.md`).

---

## ✅ Step 1 (S1) — Project scaffold — DONE

- Create the Android project (Kotlin + Jetpack Compose, Material 3), single `app` module.
- Configure `minSdk 26`, `target/compileSdk 36` (Android 16 / S22), no `INTERNET` permission.
- Create packages `domain/`, `data/`, `ui/` and base theme.
- "Hello" screen running.

**Done when:** project builds and opens the initial screen on emulator/API 36 (and/or S22).

---

## ✅ Step 2 (S3 — domain/validation, pre-Room) — DONE

- Create `FillUp` model (per `docs/data-model-decisions.md`) and `FillUpValidator`.
- Implement VAL-01..VAL-12 (block vs confirm) as pure functions (no Android) with unit tests.
- Amount/liters parsing accepting `,` and `.` and producing `amountMinor`/`litersMilli`.

**Done when:** validator tests pass covering: valid case, each VAL-01..05 blocking, VAL-06..12
confirming, and the edit case that excludes its own `id` in the odometer check.

> Note: this was the "S3" of the original backlog, brought forward to before Room so the domain
> was born pure and testable. Original S2 (Room) becomes the next step.

---

## Step 3 (S2) — Room persistence

- Create `@Entity FillUp` mirroring the decided model (`amountMinor`+`currencyCode`, `litersMilli`,
  photo/GPS nullable, timestamps).
- Create DAO (insert, update, deleteById, getById, list ordered by `filledAt` desc,
  `maxOdometerKm(excludingId)`) and `RoomDatabase` with **v1 migration**.
- Create `FillUpRepository` (interface in `domain`, impl in `data`) mapping entity↔domain.

**Done when:** repository instrumented/in-memory tests pass for CRUD + `maxOdometerKm` excluding
own id; app compiles with the DB.

---

## Step 4 (S3-UI) — Fill-up history

- `HistoryScreen` listing fill-ups (most recent first) with monthly count.
- Card: date, amount (formatted by currency), liters, odometer; indicators for photo/GPS present.
- Empty state ("No fill-ups yet") and FAB/button "New fill-up".
- `HistoryViewModel` reading from the repository (state exposed as `UiState`).

**Done when:** with fake/seeded data the list renders; empty state appears with no records; tapping
an item navigates to detail (can be a placeholder in this step).

---

## Step 5 (S4) — Create fill-up form

- `FillUpFormScreen` (create mode) with fields: odometer (number), amount (decimal), liters
  (decimal), date/time (defaults to now) and full-tank toggle (default true).
- "Suggested" odometer = last KM; numeric keyboard/decimal with `Next` IME.
- Wire the `FillUpValidator` (Step 2): paint blocking field + focus on 1st; single confirmation
  dialog listing warnings.
- On save: persist via repository and return to history.

**Done when:** happy path saves and appears in history; a blocking error prevents save and marks
the field; a warning shows confirmation and only saves on "Confirm"; rotation preserves state.

---

## Step 6 (S5) — Edit fill-up

- Reuse the form in edit mode, pre-filled with the record.
- Revalidate on save (VAL-02 excluding own `id`); update `updatedAt`.

**Done when:** editing a value persists correctly; editing odometer does not block against itself;
non-regression of the create flow.

---

## Step 7 (S6) — Receipt photo

- `PhotoState` (Empty/Capturing/Ready/Failed) in the form.
- Capture with CameraX → temp in `cacheDir` → resize (max 1600 px, JPEG q80) → insert into
  MediaStore in `Pictures/Abastecimento` with `IS_PENDING=1`; on Save publish and store `_id`.
- Cancel/discard removes the pending item (no orphan). Gallery alternative via
  `PickVisualMedia`. "Remove photo" in the form.
- Photo is **never** blocking.

**Done when:** capture saves and the photo appears in the "Abastecimento" gallery album; cancel
leaves no orphan; pick from gallery works; form saves even without photo.

---

## Step 8 (S7) — GPS location

- `LocationState` (Idle/Capturing/Captured/Denied/Unavailable) with chip in the form.
- On demand: `getCurrentLocation(PRIORITY_HIGH_ACCURACY)` with ~10s timeout; fallback
  `lastLocation` only if < 5 min.
- Permissions `FINE`/`COARSE`; denied → "Location blocked" + shortcut to app Settings (no
  automatic re-prompt). No background.
- Save with lat/lng/accuracy/capturedAt nullable; **never** blocking. Trigger together with the
  photo action.

**Done when:** with permission granted lat/lng is saved and shown; with permission denied/unavailable
the fill-up saves normally with null location and correct chip state.

---

## Step 9 (S8 + S9) — Detail and deletion

- `FillUpDetail` screen: data, price/liter (calculated), photo, location (coordinates + accuracy +
  time). Missing photo → placeholder + "Attach another". Tap photo → `ACTION_VIEW`.
- Delete with confirmation; "also delete photo from gallery" checkbox unchecked by default; if photo
  is already missing, inform and remove the record.

**Done when:** detail shows a complete record; missing photo does not break; deletion removes the
record and (only if checked) the photo; back navigation consistent.

---

## Cross-cutting (apply in every step)

- Never log lat/lng, photo URI/name, or monetary values in release.
- `./gradlew test` (domain) green at each step; lint clean.
- Keyboard/IME/edge-to-edge respected (Save visible above keyboard).
- State survives rotation (ViewModel/SavedStateHandle).
- Doc-sync on behavior change (spec/data-model/CHANGELOG/README) — rule in `AGENTS.md`.

## Suggested commit sequence

1. `chore: scaffold android project (compose, room, minSdk26 target36)`
2. `feat(domain): add FillUp model and validator (VAL-01..VAL-12)`
3. `feat(data): persist fill-ups with Room v1 and repository`
4. `feat(ui): show fill-up history list`
5. `feat(ui): add create fill-up form with validation`
6. `feat(ui): edit existing fill-up`
7. `feat(photo): capture receipt photo via CameraX and MediaStore`
8. `feat(location): capture GPS location on demand`
9. `feat(ui): add fill-up detail and deletion`
10. `docs: update README/CHANGELOG for MVP`
