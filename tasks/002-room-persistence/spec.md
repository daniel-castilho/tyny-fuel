# Technical Specification — Room Persistence (Step 3 / S2)

**Status:** Ready for Implementation
**Epic:** 1 — Record fill-up (`tasks/001-registrar-abastecimento/`)
**Companions:** `backlog.md` · `implementation-sequence.md` · `dev-prompt.md`
**Prerequisites completed:** Step 1 (scaffold, commit `49f7848`) · Step 2 (domain, commit `c21c9e2`, green CI)

**Sources of truth (read before implementing):** `AGENTS.md` ·
`docs/data-model-decisions.md` (§1–§8) · `docs/adr/0002` (local currency) ·
`docs/adr/0003` (photo by `_id`) · `tasks/001-registrar-abastecimento/spec.md`

---

## 1. Purpose & Scope

### In Scope (this package)

- Room `fill_up` table (schema v1) exactly as per `docs/data-model-decisions.md` §1.
- Domain persistence port: `FillUpRepository` (interface in `domain/`).
- Room implementation in `data/`: `FillUpEntity`, `FillUpDao`, `AppDatabase`,
  `RoomFillUpRepository`, and entity↔domain mapping.
- Tests: mapper round-trip in JVM and instrumented test with in-memory Room database.

### Out of Scope (do not implement now)

UI/screens, photo (CameraX/MediaStore), GPS, schema migrations, backup, `Flow`/observables in
the repository, DI frameworks, multiple entities/vehicles, any dependency outside the list
approved in §5, and any behavior change already locked in Steps 1–2.

---

## 2. Inherited decisions (do not reopen)

| Decision | Source |
| :--- | :--- |
| Single `fill_up` entity; derived fields are **not** stored; no `UNIQUE(filledAt, odometerKm)` | data-model §1 |
| Money: `amountMinor` + `currencyCode` ISO 4217 **with no conversion on entry** (default CAD; JPY=0, KWD=3…) | data-model §2 · ADR-0002 |
| Liters in `litersMilli`; odometer `Int`; instants UTC millis | data-model §3–§4 |
| Odometer monotonicity is a domain validation, **not** a DB constraint | data-model §4 |
| Photo by `photoMediaId` (MediaStore `_id`); nullable GPS | data-model §5–§6 · ADR-0003 |
| `domain/` is pure Kotlin; the Room entity **must not leak** to `domain/`/`ui/` | `AGENTS.md` rules 1–2 |

---

## 3. Technical solution

### 3.1 Schema (`data/FillUpEntity.kt`)

One `@Entity(tableName = "fill_up")`, indexes on `filledAt` and `odometerKm`:

| Column (entity) | Room/Kotlin type | Default | Mirrors (`FillUp` domain) |
| :--- | :--- | :--- | :--- |
| `id` | `Long` PK auto-generate | `0` | `id` |
| `odometerKm` | `Int` | — | `odometerKm` |
| `amountMinor` | `Long` | — | `amountMinor` |
| `currencyCode` | `String` | `"CAD"` | `currencyCode` |
| `litersMilli` | `Long` | — | `litersMilli` |
| `filledAt` | `Long` | — | `filledAtMillis` |
| `isFullTank` | `Boolean` | `true` | `isFullTank` |
| `photoMediaId` | `Long?` | `null` | `photoMediaId` |
| `photoDisplayName` | `String?` | `null` | `photoDisplayName` |
| `latitude` / `longitude` | `Double?` | `null` | `latitude` / `longitude` |
| `locationAccuracyM` | `Float?` | `null` | `locationAccuracyM` |
| `locationCapturedAt` | `Long?` | `null` | `locationCapturedAtMillis` |
| `createdAt` / `updatedAt` | `Long` | `0` | `createdAtMillis` / `updatedAtMillis` |

### 3.2 Repository contract (`domain/FillUpRepository.kt`)

Pure domain interface (only `domain/` types; no `androidx.*`/`android.*` imports):

```kotlin
interface FillUpRepository {
    suspend fun add(fillUp: FillUp): Long          // ignores input id; returns generated id
    suspend fun update(fillUp: FillUp): Boolean    // true if a row was updated
    suspend fun deleteById(id: Long): Boolean      // true if a row was deleted
    suspend fun getById(id: Long): FillUp?         // null if missing
    suspend fun listAll(): List<FillUp>            // most recent first (filledAt DESC, id DESC)
    suspend fun maxOdometerKmExcluding(id: Long?): Int?  // null = no exclusion (create)
    suspend fun lastFillUp(): FillUp?              // greatest filledAt (tiebreak: greatest id)
}
```

Behavioral contracts:

- `add` always inserts (auto-generate id); never silently upserts.
- `update`/`deleteById` reflect affected rows (`> 0`) — `false` for missing id, no exception.
- `maxOdometerKmExcluding(null)` = overall `MAX(odometerKm)`; with id = maximum excluding that record
  (support for VAL-02 on edit). Empty table / no resulting rows → `null`.
- "Last" = most recent by `filledAt` (tiebreak `id DESC`), **not** greatest odometer — whoever needs the
  greatest odometer uses `maxOdometerKmExcluding`.

### 3.3 DAO and mapping (`data/`)

- `FillUpDao`: `suspend` functions with `@Insert` (returns `Long`), `@Update` (returns rows),
  `@Query` for delete-by-id, get-by-id, ordered list, `MAX(odometerKm)` with exclusion, and
  `getMostRecent` (`ORDER BY filledAt DESC, id DESC LIMIT 1`).
- Explicit field-by-field mappers (`FillUp.toEntity()` / `FillUpEntity.toDomain()`, `internal`
  visibility), translating only the `*Millis` ↔ column names (§3.1). No reflection/partial copy.
- `RoomFillUpRepository(dao)` maps on input and output; no `data/` type appears in the
  public signatures of the repository.

### 3.4 Database (`data/AppDatabase.kt`)

- `@Database(entities = [FillUpEntity::class], version = 1, exportSchema = false)`.
- Factory `AppDatabase.create(context)` using `context.applicationContext`, file name
  `"tyny-fuel.db"`. No migration/destructive-fallback builders in this step (schema starts at v1 and is
  pre-release; migration policy is deferred in `AGENTS.md`).

---

## 4. Resulting architecture

```
com.danielcastilho.tinyfuel/
├── domain/  FillUp.kt · MoneyParser.kt · FillUpValidator.kt · FillUpRepository.kt (new)
└── data/    FillUpEntity.kt · FillUpDao.kt · AppDatabase.kt ·
             RoomFillUpRepository.kt · FillUpMappers.kt        (all new)
```

Manual injection: whoever builds the graph (App/future `MainActivity`) calls `AppDatabase.create(ctx)`,
gets `fillUpDao()`, and builds `RoomFillUpRepository(dao)`. No DI framework.

---

## 5. Approved dependencies (only ones allowed in this package)

Versions **only** in `gradle/libs.versions.toml`:

| Coordinate | Version | Usage |
| :--- | :--- | :--- |
| `androidx.room:room-runtime` | 2.7.2 | runtime |
| `androidx.room:room-ktx` | 2.7.2 | `suspend` support |
| `androidx.room:room-compiler` | 2.7.2 | via **KSP** (no kapt) |
| `com.google.devtools.ksp` (plugin) | 2.2.20-2.0.4 | matches Kotlin 2.2.20 |
| `androidx.test.ext:junit` | 1.3.0 | `androidTest` only |

Environment prerequisite: **JDK 21** for Gradle (Android Studio SDK/JDK).
**Do not** use a newer JDK installed on PATH (e.g., 27) — pinned Gradle 8.13 does not support it;
on a toolchain error, stop and report, do not swap versions on your own.

---

## 6. Tests and acceptance criteria

| # | Criterion | Verification |
| :--- | :--- | :--- |
| A1 | Schema v1 with columns/indexes from §3.1 | Entity inspection + green build |
| A2 | `add` returns generated id; `getById` does full round-trip (including nulls) | Instrumented test (in-memory DB) |
| A3 | `listAll` returns most recent first | Instrumented test |
| A4 | `maxOdometerKmExcluding(null)` and with own-record exclusion (VAL-02) | Instrumented test |
| A5 | `lastFillUp` = greatest `filledAt` (id tiebreak) | Instrumented test |
| A6 | `update`/`deleteById` return affected rows; missing id → `false`/`null`, no exception | Instrumented test |
| A7 | Mappers preserve **all** fields (with and without photo/GPS) | JVM test `FillUpMappersTest` in `./gradlew test` |
| A8 | `domain/` stays pure | `bash scripts/check-boundaries.sh` + `--self-test` PASS |
| A9 | No dependency outside §5; no UI/migration/Flow | Diff reviewed against this spec |

Reference commands: `./gradlew test lint assembleDebug assembleDebugAndroidTest` and, for the
instrumented test, `./gradlew connectedDebugAndroidTest` (S22 or API 36 emulator).
Current CI does not run connected tests — the instrumented run is dev/local environment evidence;
if unavailable, record the gap explicitly instead of pretending green.

---

## 7. Documentation deliverables (dev doc-sync)

In the same change set/commit as the code: `CHANGELOG.md` (`[Unreleased]` ← Step 3) · `README.md`
(Current State) · `AGENTS.md` (debt item 5: Steps 1–3) · `docs/coding-standards.md` §1
(Room no longer "to be added") · `docs/testing-playbook.md` §2 (Repository/Room row).
Numbers cited in the final report (tests, SHAs) only from pasted command outputs.

## 8. Risks and notes to the implementer

- **KSP × Kotlin:** if KSP plugin 2.2.20-2.0.4 does not resolve with pinned Kotlin, **stop and
  report** — do not migrate to kapt nor change versions without approval.
- `allowMainThreadQueries()` is **only** in the in-memory test builder; never in `AppDatabase.create`.
- Do not alter Step 2 `FillUp`/validator/parser in this package (diffs there = scope regression).
- Trivial rollback: revert this step's commit (v1 schema pre-release, no user data).
