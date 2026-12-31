# Record Fill-up — Product Backlog

**Companions:** `spec.md` · `implementation-sequence.md` · `dev-prompt.md` (future)
**Epic Goal:** Allow the driver to record, consult, and correct vehicle fill-ups (odometer,
amount, liters, date/time, receipt photo, and GPS), simply and reliably, 100% offline.
**Scope:** MVP stories (S1–S9) · Future stories listed separately

---

## Story Map

```text
MVP (Epic 1 - Record fill-up)
FOUNDATION
S1 Project scaffold (Kotlin + Compose + Room) + base structure

DATA
S2 FillUp entity + Room DAO (v1 migration) + repository

MAIN FLOW
S3 Fill-up history (list + monthly count)         -> S4 Form (create) with validation
                                                   -> S5 Edit existing fill-up

CAPTURE
S6 Receipt photo (CameraX/MediaStore) + gallery    -> S7 GPS location (Fused) + chip

DETAIL / MANAGEMENT
S8 Fill-up detail (data + photo + location)        -> S9 Delete (confirm + optional photo)

FUTURE (not MVP)
F1 1-tap "repeat last"                    F2 Full-tank consumption (km/L)
F3 CSV export                             F4 Reminders / useful summary
F5 Multi-vehicle                          F6 OCR / totalization / charts
```

---

## Stories Breakdown

| ID | Story Title | Priority | Target Modules / Components | Notes |
| :--- | :--- | :--- | :--- | :--- |
| **S1** | Create Android project (Kotlin, Compose Material 3, minSdk 26, target/compile 36) with packages `domain/` `data/` `ui/` and base theme | Must | Gradle, `app`, manifest (no `INTERNET`) | Base of everything; "Hello" build running on S22/API 36 |
| **S2** | Model `FillUp` and persist in Room (v1) with repository and explicit migration | Must | `domain` (model) + `data` (Entity/DAO/DB/Repo) | Money as `amountMinor`+`currencyCode` (CAD); `litersMilli`; GPS/photo nullable; see `docs/data-model-decisions.md` |
| **S3** | Display fill-up history (most recent first) with monthly count | Must | `ui` history + ViewModel + Repo | Empty state; card shows date, amount, liters, odometer and photo/location indicators |
| **S4** | Record fill-up (form KM, amount, liters, date/time) with 2-level validation | Must | `ui` form + `domain/FillUpValidator` | VAL-01..12; block vs confirm; "suggested = last odometer"; default date/time = now; no negative; `,`/`.` accepted |
| **S5** | Edit an existing fill-up | Must | `ui` form (edit mode) + Repo | Pre-fill; revalidate; VAL-02 excludes own `id`; update `updatedAt` |
| **S6** | Attach receipt photo (CameraX capture or gallery) saved to MediaStore | Must | `data` (MediaStore/CameraX) + `ui` (PhotoState) | `Pictures/Abastecimento`, `IS_PENDING` flow, resize 1600px/JPEG q80; discard without orphan; gallery via `PickVisualMedia`; never blocks |
| **S7** | Capture fill-up GPS (on demand) and display precision chip | Must | `data` (FusedLocation) + `ui` (LocationState) | `getCurrentLocation`+10s timeout, fallback `lastLocation`<5min; permission denied = "Blocked" with Settings; never blocks; no background/geocoding |
| **S8** | Fill-up detail screen (data + price/liter + photo + location) | Must | `ui` detail | Missing photo → placeholder+"Attach another"; tap photo opens `ACTION_VIEW`; coordinates+accuracy+time; no map |
| **S9** | Delete fill-up with confirmation (photo kept by default) | Must | `ui` + Repo | Confirm dialog; "also delete photo from gallery" checkbox unchecked by default; handles already-missing photo |

### Future (parking lot, not in MVP)

| ID | Story Title | Notes |
| :--- | :--- | :--- |
| **F1** | "Repeat last fill-up" in 1 tap | Reuse last liters/amount; user confirms odometer/date |
| **F2** | Full-tank consumption (km/L) | Depends on consistent `isFullTank`; calculated, not stored |
| **F3** | CSV export | Share local file; no server |
| **F4** | Reminders / useful summary | Low priority; depends on real usage |
| **F5** | Multi-vehicle | Requires `vehicleId` and schema/migration; not MVP |
| **F6** | OCR / price totalization / charts | Explicitly out of scope now |
